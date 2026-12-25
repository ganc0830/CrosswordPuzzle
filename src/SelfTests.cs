using System.IO;
using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Imaging;
namespace CrosswordPuzzle;

static class SelfTests
{
    static void Assert(bool test,string what) { if(!test)throw new InvalidOperationException(what); }
    public static string Run()
    {
        var boards=Puzzle.All;
        var words=boards.SelectMany(p=>p.Words).ToArray();
        Assert(boards.Length==30 && boards.All(p=>p.Words.Count==8) && words.Select(w=>w.Answer).Distinct().Count()==240,"count");
        Assert(words.All(w=>w.Clue.Length>0 && w.Clue.All(c=>c is >= ' ' and <= '~') &&
            !w.Clue.Contains(w.Answer,StringComparison.OrdinalIgnoreCase)) &&
            words.Select(w=>w.Clue).Distinct().Count()==240,"English clues");
        int intersections=0,cells=0;
        var book=new Notebook();
        foreach(var p in boards)
        {
            var play=new Game(p,book.Boards[Array.IndexOf(boards,p)]);
            Assert(p.Width<=14 && p.Height<=14 && p.Key.Keys.Min()>=0,"bounds");
            var seen=new HashSet<int>(p.Words[0].Cells);
            for(int j=0;j<8;j++) foreach(var w in p.Words.Where(w=>w.Cells.Any(seen.Contains)))seen.UnionWith(w.Cells);
            Assert(seen.SetEquals(p.Key.Keys),"connected");
            foreach(int pos in p.Key.Keys)
            {
                cells++;
                var through=p.Words.Where(w=>w.Cells.Contains(pos)).ToArray();
                Assert(through.Length==through.Select(w=>w.Down).Distinct().Count(),"overlap");
                if(through.Length==2)
                {
                    intersections++;
                    play.Select(through[0],pos);play.Pick(pos);
                    Assert(play.Active==through[1] && play.Cursor==pos,"cross");
                }
                foreach(int step in new[]{1,Puzzle.Stride})
                {
                    if(!p.Key.ContainsKey(pos+step))continue;
                    Assert(through.Count(w=>w.Cells.Contains(pos+step))==1,"unclued");
                    play.Pick(pos);play.Move(step);Assert(play.Cursor==pos+step,"arrow");
                    play.Move(-step);Assert(play.Cursor==pos,"reverse");
                }
                Assert(p.Key[pos] is >= 'A' and <= 'Z',"alphabet");
            }
            play.Restart();play.Next(-1);Assert(play.State.WordIndex==7,"wrap");
            play.Next();int first=play.Cursor;
            play.Type(p.Key[first]=='Z'?'X':'Z');play.Check();
            Assert(play.Errors.SetEquals([first]),"check");
            play.Erase(false);Assert(play.Errors.Count==0 && play.State.Ink.Count==0,"delete");
            play.Type('A');play.Erase(true);Assert(play.State.Ink.Count==0,"backspace");
            for(int k=0;k<p.Key.Count;k++)play.Hint();
            Assert(play.Done && play.State.Hints==p.Key.Count,"hints");
            play.Restart();Assert(play.State.Earned && !play.Done && play.State.Hints==0,"restart");
            foreach(var w in p.Words)
            {
                play.Select(w);
                foreach(char ch in w.Answer)play.Type(ch);
            }
            Assert(play.Done && play.State.Best==0,"typing");
            play.Erase(true);Assert(play.Done,"freeze");
        }
        Assert(book.Completed==30,"complete");
        book.Mark(words[0]);book.Mark(words[0]);book.Mark(words[1]);book.Later();
        Assert(book.Review.Count==2 && !book.Recall("XXX") && book.Recall(words[1].Answer),"review");
        string path=Path.Combine(Path.GetTempPath(),"CrosswordPuzzle-"+Guid.NewGuid(),"test.json");
        try
        {
            book.Current=29;book.Save(path);book.Save(path);
            var b=Notebook.Read(path,out var err);Assert(err=="" && b.Current==29 && b.Completed==30 && b.Review.SequenceEqual([words[0].Answer]) && new Game(boards[29],b.Boards[29]).Done,"save");
            File.WriteAllText(path,"{");b=Notebook.Read(path,out err);
            Assert(err.Contains("备份") && !File.Exists(path) && b.Completed==0,"backup");
        }
        finally
        {
            if(File.Exists(path))File.Delete(path);
            foreach(var f in Directory.GetFiles(Path.GetDirectoryName(path)!,"test.json.backup-*"))File.Delete(f);
            Directory.Delete(Path.GetDirectoryName(path)!);
        }
        return $"PASS 30 boards, 240 unique words with English clues, {cells} cells, {intersections} intersections. Bounds, connectivity, no stray adjacency, typing, navigation, direction, correction, erase, hints, completion, best, review, save/reload, recovery.";
    }
}

public partial class MainWindow
{
    // Render only synthetic in-memory games. Never load a player's save.
    public static void Examples(string folder)
    {
        var view=new MainWindow(null);
        var surface=view.Surface;
        void Frame(string name,int width=1080,int height=760)
        {
            surface.Measure(new Size(width,height));surface.Arrange(new Rect(0,0,width,height));surface.UpdateLayout();
            var bmp=new RenderTargetBitmap(width,height,96,96,PixelFormats.Pbgra32);
            bmp.Render(surface);
            var encoder=new PngBitmapEncoder();
            encoder.Frames.Add(BitmapFrame.Create(bmp));
            using var output=new FileStream(Path.Combine(folder,name+".png"),FileMode.CreateNew);
            encoder.Save(output);
        }
        Frame("01-start");
        foreach(var w in view.game.Board.Words.Take(3))
        {
            view.game.Select(w);
            foreach(var c in w.Answer)view.game.Type(c);
        }
        view.game.Select(view.game.Board.Words[3]);
        view.game.Type('C');view.game.Type('A');view.Refresh();
        Frame("02-cross");
        view.game.Type('X');view.Check(view,new RoutedEventArgs());Frame("03-check");
        view.Reveal(view,new RoutedEventArgs());
        foreach(var w in view.game.Board.Words)
        {
            view.game.Select(w);
            foreach(var c in w.Answer)view.game.Type(c);
        }
        view.game.Select(view.game.Board.Words[4]);view.Refresh();Frame("04-finish");
        view.ReviewOpen(view,new RoutedEventArgs());Frame("06-recall");view.ReviewClose(view,new RoutedEventArgs());
        view.Open(29);
        foreach(var w in view.game.Board.Words.Take(4))
        {
            view.game.Select(w);
            foreach(char ch in w.Answer)view.game.Type(ch);
        }
        view.Refresh();Frame("05-ocean");
        Frame("small",890,620);
        view.Close();
    }
}
