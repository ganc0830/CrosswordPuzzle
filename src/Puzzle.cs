using System.IO;
using System.Text.Json;

namespace CrosswordPuzzle;

public record Word(int Number, bool Down, string Answer, string Clue, int[] Cells)
{
    public string Label => Number + (Down ? " ↓" : " →");
}

public sealed class Puzzle
{
    public const int Stride = 64;
    public static readonly Puzzle[] All = Load();
    public const int PerLevel=1000;
    public int Difficulty { get; private set; }
    public int Legacy { get; private set; }
    public static readonly int[] LegacyMap=All.Select((p,i)=>(p,i)).Where(t=>t.p.Legacy>=0)
        .OrderBy(t=>t.p.Legacy).Select(t=>t.i).ToArray();
    public static readonly Dictionary<string,int> Index=BuildIndex();
    static Dictionary<string,int> BuildIndex()
    {
        var index=new Dictionary<string,int>();
        for(int i=0;i<All.Length;i++)
            foreach(var w in All[i].Words)index.TryAdd(w.Answer,i);
        return index;
    }
    public static readonly string[] Levels = ["初学者","大学四级","大学六级","雅思","托福"];
    
    public string Title { get; }
    public List<Word> Words { get; } = [];
    public SortedDictionary<int,char> Key { get; } = [];
    public Dictionary<int,int> Starts { get; } = [];
    public int Width => 1 + Key.Keys.Max(i => i % Stride);
    public int Height => 1 + Key.Keys.Max(i => i / Stride);

    private Puzzle(string title) => Title=title;
    static Puzzle[] Load()
    {
        using var reader=new StreamReader(typeof(Puzzle).Assembly.GetManifestResourceStream("CrosswordPuzzle.puzzles.txt")!);
        List<Puzzle> data=[];
        while(reader.ReadLine() is string line)
        {
            if(line.StartsWith('#')) { var head=line[1..].Split('|',3);data.Add(new(head[2]){Difficulty=int.Parse(head[0]),Legacy=int.Parse(head[1])}); continue; }
            if(string.IsNullOrWhiteSpace(line)) continue;
            var p=data[^1];
            var a=line.Split(' ',5);
            int first=int.Parse(a[0])+Stride*int.Parse(a[1]);
            bool down=a[2]=="1";
            p.Starts.TryAdd(first,p.Starts.Count+1);
            var cells=Enumerable.Range(0,a[3].Length).Select(j=>first+j*(down?Stride:1)).ToArray();
            p.Words.Add(new(p.Starts[first],down,a[3],a[4],cells));
            for(int i=0;i<cells.Length;i++)
                if(!p.Key.TryAdd(cells[i],a[3][i]) && p.Key[cells[i]]!=a[3][i])
                    throw new InvalidDataException(line);
        }
        return data.ToArray();
    }
}

public sealed class Progress
{
    public Dictionary<int,char> Ink { get; set; } = [];
    public int Hints { get; set; }
    public bool Earned { get; set; }
    public int? Best { get; set; }
    public int WordIndex { get; set; }
    public int Offset { get; set; }
}

public sealed class Notebook
{
    public List<string> Review { get; set; }=[];
    public void Mark(Word w)
    {
        if(!Review.Contains(w.Answer))Review.Add(w.Answer);
    }
    public bool Recall(string guess)
    {
        if(Review.Count==0 || guess!=Review[0])return false;
        Review.RemoveAt(0);return true;
    }
    public void Later()
    {
        if(Review.Count<2)return;
        Review.Add(Review[0]);Review.RemoveAt(0);
    }
    public int Current { get; set; }
    public Dictionary<int,Progress> Saved {get;set;}=[];
    [System.Text.Json.Serialization.JsonIgnore]
    public Progress[] Boards {get;}=Puzzle.All.Select(_=>new Progress()).ToArray();
    [System.Text.Json.Serialization.JsonIgnore]
    public int Completed => Boards.Count(b=>b.Earned);
    public sealed record OldSave(int Current,Progress[] Boards,List<string> Review);
    public static Notebook Migrate(OldSave old)
    {
        if(old.Boards.Length!=30)throw new InvalidDataException();
        var b=new Notebook{Current=Puzzle.LegacyMap[old.Current],Review=old.Review??[]};
        for(int j=0;j<30;j++)
        {
            var state=old.Boards[j];
            state.Ink=state.Ink.ToDictionary(x=>x.Key/32*Puzzle.Stride+x.Key%32,x=>x.Value);
            b.Saved[Puzzle.LegacyMap[j]]=state;
            b.Boards[Puzzle.LegacyMap[j]]=state;
        }
        return b;
    }
    public static Notebook Read(string path, out string error)
    {
        error="";
        var legacy=Path.Combine(Path.GetDirectoryName(path)!,"progress.json");
        bool upgrade=!File.Exists(path) && Path.GetFileName(path)=="progress-5000.json" && File.Exists(legacy);
        if(!upgrade && !File.Exists(path)) return new();
        try
        {
            var b=upgrade?Migrate(JsonSerializer.Deserialize<OldSave>(File.ReadAllText(legacy))!)
                :JsonSerializer.Deserialize<Notebook>(File.ReadAllText(path))!;
            foreach(var pair in b.Saved)b.Boards[pair.Key]=pair.Value;
            if(b.Current<0 || b.Current>=Puzzle.All.Length || b.Boards.Length!=Puzzle.All.Length) throw new InvalidDataException();
            for(int i=0;i<b.Boards.Length;i++)
            {
                var s=b.Boards[i]; var p=Puzzle.All[i];
                if(s.Hints<0 || s.Best<0 || s.Offset<0 || s.Offset>=p.Words[s.WordIndex].Cells.Length ||
                   s.Ink.Any(kv=>!p.Key.ContainsKey(kv.Key) || kv.Value is <'A' or >'Z')) throw new InvalidDataException();
            }
            b.Review=(b.Review??[]).Where(Puzzle.Index.ContainsKey).Distinct().ToList();
            return b;
        }
        catch
        {
            if(upgrade){error="旧版存档无法导入，原件已保留";return new();}
            try { File.Move(path,path+".backup-"+DateTime.UtcNow.Ticks); error="异常存档已备份，开始新进度"; }
            catch { error="无法备份旧存档，本次仅练习"; }
            return new();
        }
    }
    public void Save(string path)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(path)!);
        for(int i=0;i<Boards.Length;i++)
        {
            var b=Boards[i];
            if(b.Earned || b.Ink.Count>0 || b.WordIndex!=0 || b.Offset!=0 || b.Hints>0)Saved[i]=b;
            else Saved.Remove(i);
        }
        File.WriteAllText(path+".tmp",JsonSerializer.Serialize(this));
        File.Move(path+".tmp",path,true);
    }
}

public sealed class Game(Puzzle puzzle,Progress state)
{
    public Puzzle Board { get; }=puzzle;
    public Progress State { get; }=state;
    public Word Active => Board.Words[State.WordIndex];
    public int Cursor => Active.Cells[State.Offset];
    public HashSet<int> Errors { get; }=[];
    public bool Correct(int cell)=>State.Ink.GetValueOrDefault(cell)==Board.Key[cell];
    public bool Solved(Word w)=>w.Cells.All(Correct);
    public int Count=>Board.Words.Count(Solved);
    public bool Done=>Count==Board.Words.Count;
    public void Select(Word w,int? cell=null)
    {
        State.WordIndex=Board.Words.IndexOf(w);
        State.Offset=cell.HasValue ? Array.IndexOf(w.Cells,cell.Value) : 0;
    }
    public void Pick(int cell)
    {
        var choices=Board.Words.Where(w=>w.Cells.Contains(cell)).ToList();
        if(choices.Count==0)return;
        var chosen=choices.Contains(Active) ? Active : choices[0];
        if(cell==Cursor && choices.Count==2) chosen=choices.First(w=>w!=Active);
        Select(chosen,cell);
    }
    public void Move(int delta)
    {
        var w=Board.Words.FirstOrDefault(w=>w.Down==(Math.Abs(delta)==Puzzle.Stride) &&
            w.Cells.Contains(Cursor) && w.Cells.Contains(Cursor+delta));
        if(w!=null) Select(w,Cursor+delta);
    }
    public void Next(int step=1,bool skip=false)
    {
        int n=Board.Words.Count;
        for(int j=1;j<=n;j++)
        {
            var w=Board.Words[(State.WordIndex+step*j+n)%n];
            if(skip && Solved(w))continue;
            Select(w);
            return;
        }
    }
    public void Type(char c)
    {
        if(Done || c is <'A' or >'Z')return;
        State.Ink[Cursor]=c;
        Errors.Remove(Cursor);
        if(State.Offset+1<Active.Cells.Length)State.Offset++;
        else if(Solved(Active))Next(1,true);
        Finish();
    }
    void Finish()
    {
        if(!Done)return;
        State.Earned=true;
        State.Best=Math.Min(State.Best??int.MaxValue,State.Hints);
    }
    public void Erase(bool back)
    {
        if(Done)return;
        if(back && !State.Ink.ContainsKey(Cursor) && State.Offset>0)State.Offset--;
        State.Ink.Remove(Cursor);
        Errors.Remove(Cursor);
    }
    public Word? Hint()
    {
        if(Done)return null;
        if(Solved(Active))Next(1,true);
        var helped=Active;
        var cells=Active.Cells;
        int target=cells.Skip(State.Offset).Concat(cells.Take(State.Offset)).First(i=>!Correct(i));
        State.Offset=Array.IndexOf(cells,target);
        State.Hints++;
        Type(Board.Key[target]);
        if(!Done && Solved(Active))Next(1,true);
        return helped;
    }
    public void Check()
    {
        Errors.Clear();
        foreach(int cell in State.Ink.Keys.Where(i=>!Correct(i))) Errors.Add(cell);
        if(Errors.Count>0 && Cursor!=Errors.First())Pick(Errors.First());
    }
    public void Restart()
    {
        State.Ink.Clear(); State.Hints=State.Offset=State.WordIndex=0;
        Errors.Clear();
    }
}
