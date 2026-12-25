using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Automation;

namespace CrosswordPuzzle;
public partial class MainWindow : Window
{
    readonly Notebook book;
    readonly string? path;
    readonly Dictionary<int,(Border Tile,TextBlock Letter,TextBlock Number)> tiles=[];
    readonly List<(Button Button,TextBlock Label,TextBlock End)> rows=[];
    Game game=null!;
    string storage="";
    static SolidColorBrush Paint(string hex)
    {
        var b=(SolidColorBrush)new BrushConverter().ConvertFromString(hex)!;
        b.Freeze();return b;
    }
    static readonly Brush Blue=Paint("#0071e3"),Link=Paint("#0066cc"), Light=Paint("#deeeff"),Edge=Paint("#c6cbd3"),
        Ink=Paint("#1d1d1f"),Grey=Paint("#6e6e73"),Red=Paint("#cf2921");
    public MainWindow(string? file)
    {
        InitializeComponent();
        Width=Math.Min(Width,SystemParameters.WorkArea.Width);
        Height=Math.Min(Height,SystemParameters.WorkArea.Height);
        path=file;
        book=path==null ? new() : Notebook.Read(path,out storage);
        if(storage.StartsWith("无法") || storage.StartsWith("旧版存档无法"))path=null;
        Loaded+=(_,_)=>Surface.Focus();
        Open(book.Current);
    }
    Button Chip(string text,Action click)
    {
        var b=new Button{Style=(Style)FindResource("Tile"),Content=text,Padding=new Thickness(10,3,10,3),FontSize=14,MinHeight=40,Focusable=false};
        b.Click+=(_,_)=>click();
        return b;
    }
    void Open(int index)
    {
        book.Current=index;
        game=new Game(Puzzle.All[index],book.Boards[index]);
        var p=game.Board;
        overview=false;
        int level=index/Puzzle.PerLevel;
        Overline.Text=$"{Puzzle.Levels[level]}    /    第 {index+1} 关    /    难度 {p.Difficulty/100.0:0.00}";
        Heading.Text=p.Title;
        Levels.Children.Clear();
        Query.Clear();
        Previous.IsEnabled=index>0;
        Following.IsEnabled=index<Puzzle.All.Length-1;
        Pan.ScrollToHome();
        for(int i=0;i<5;i++)
        {
            int start=i*Puzzle.PerLevel;
            var b=Chip(Puzzle.Levels[i],()=>{
                if(book.Current/Puzzle.PerLevel==start/Puzzle.PerLevel)return;
                int next=Enumerable.Range(start,Puzzle.PerLevel).FirstOrDefault(j=>!book.Boards[j].Earned,start);
                Open(next);
            });
            b.ToolTip=$"第 {start+1}–{start+1000} 关";b.Width=83;b.Margin=new Thickness(0);b.MinHeight=37;
            b.BorderThickness=new Thickness(0);b.Background=i==level?Brushes.White:Brushes.Transparent;
            b.FontWeight=i==level?FontWeights.Bold:FontWeights.Normal;
            Levels.Children.Add(b);
        }
        tiles.Clear();BoardView.Children.Clear();
        BoardView.Width=p.Width*62;BoardView.Height=p.Height*62;
        FitBoard();
        foreach(int pos in p.Key.Keys)
        {
            var t=new TextBlock{FontSize=31,FontFamily=new FontFamily("Segoe UI"),FontWeight=FontWeights.SemiBold,
                Margin=new Thickness(0,9,0,0),VerticalAlignment=VerticalAlignment.Center,HorizontalAlignment=HorizontalAlignment.Center};
            var number=new TextBlock{FontFamily=new FontFamily("Segoe UI"),FontSize=Math.Max(p.Width,p.Height)>10?19:15,FontWeight=FontWeights.SemiBold,Margin=new Thickness(3,-2,0,0),
                Text=p.Starts.TryGetValue(pos,out int n)?n.ToString():""};
            var g=new Grid();g.Children.Add(number);g.Children.Add(t);
            var tile=new Border{Width=59,Height=59,CornerRadius=new CornerRadius(8),BorderThickness=new Thickness(1.4),Child=g,Cursor=Cursors.Hand};
            Canvas.SetLeft(tile,pos%Puzzle.Stride*62+1.5);Canvas.SetTop(tile,pos/Puzzle.Stride*62+1.5);
            tile.MouseLeftButtonDown+=(_,e)=>{game.Pick(pos);Refresh();e.Handled=true;};
            tiles[pos]=(tile,t,number); BoardView.Children.Add(tile);
        }
        rows.Clear();Clues.Children.Clear();
        foreach(var word in p.Words)
        {
            var b=Chip("",()=>{game.Select(word);Refresh();});
            b.Margin=new Thickness(0,1,0,1);b.Padding=new Thickness(8,2,8,2);
            b.Background=Brushes.Transparent;b.BorderThickness=new Thickness(0);
            var line=new Grid();
            line.ColumnDefinitions.Add(new ColumnDefinition{Width=new GridLength(42)});
            line.ColumnDefinitions.Add(new ColumnDefinition());
            line.ColumnDefinitions.Add(new ColumnDefinition{Width=new GridLength(29)});
            var label=new TextBlock{Text=word.Label,FontSize=15,FontWeight=FontWeights.SemiBold,VerticalAlignment=VerticalAlignment.Center};
            var clue=new TextBlock{Text=word.Clue,FontFamily=new FontFamily("Segoe UI"),TextWrapping=TextWrapping.Wrap,VerticalAlignment=VerticalAlignment.Center,FontSize=14};
            var end=new TextBlock{FontSize=13,HorizontalAlignment=HorizontalAlignment.Right,VerticalAlignment=VerticalAlignment.Center};
            Grid.SetColumn(clue,1);Grid.SetColumn(end,2);line.Children.Add(label);line.Children.Add(clue);line.Children.Add(end);
            b.Content=line;
            b.HorizontalContentAlignment=HorizontalAlignment.Stretch;
            AutomationProperties.SetName(b,word.Label+" "+word.Clue);
            rows.Add((b,label,end));Clues.Children.Add(b);
        }
        Scroller.ScrollToTop();
        Refresh();
    }
    void Persist()
    {
        if(path!=null)
        {
            try {book.Save(path);if(storage.StartsWith("写入"))storage="";}
            catch {storage="写入失败，请检查存档目录权限";}
        }
        }
    void Refresh(string? note=null)
    {
        Persist();
        var p=game.Board;var s=game.State;var active=game.Active;
        bool done=game.Done;
        Total.Text=$"通关 {book.Completed}/5000";
        ReviewButton.Content=$"错词本  {book.Review.Count}";
        Counter.Text=$"拼对  {game.Count} / 8  词";
        Where.Text=$"{(s.Earned?"✓  ":"")}{book.Current+1} / 5000";
        Meter.Children.Clear();
        for(int i=0;i<8;i++) Meter.Children.Add(new Border{Width=13,Height=5,Margin=new Thickness(1.5,0,1.5,0),CornerRadius=new CornerRadius(3),Background=i<game.Count?Blue:Paint("#e8e8ed")});
        foreach(var (pos,item) in tiles)
        {
            bool current=!done && pos==game.Cursor;
            bool on=!done && active.Cells.Contains(pos);
            bool error=game.Errors.Contains(pos);
            bool solved=p.Words.Any(w=>w.Cells.Contains(pos)&&game.Solved(w));
            item.Tile.Background=error?Paint("#ffebe9"):current?Blue:on?Light:solved?Paint("#edf5ff"):Brushes.White;
            item.Tile.BorderBrush=error?Red:current?Blue:on?Paint("#7ab6f6"):solved?Paint("#b6d6f8"):Edge;
            item.Letter.Text=s.Ink.TryGetValue(pos,out char ch)?ch.ToString():"";
            item.Letter.Foreground=error?Red:current?Brushes.White:solved?Link:Ink;
            item.Number.Foreground=error?Red:current?Brushes.White:on?Link:Grey;
        }
        for(int i=0;i<rows.Count;i++)
        {
            var w=p.Words[i];var row=rows[i];
            bool selected=w==active && !done;
            row.Button.Background=selected?Light:Brushes.Transparent;
            row.Button.Foreground=selected?Link:Ink;
            row.Label.Foreground=selected?Link:Grey;
            row.End.Text=game.Solved(w)?"✓":w.Cells.Length.ToString();
            row.End.Foreground=game.Solved(w)||selected?Link:Grey;
        }
        Badge.Text=done?"本关完成    /    8 个单词全部正确":$"线索 {active.Number}    ·    {(active.Down?"纵向 ↓":"横向 →")}    ·    {active.Cells.Length} 个字母";
        Prompt.Text=done?(s.Hints==0?"独立完成，没用提示！":"全部填对了！"):active.Clue;
        Preview.Text=done?$"本次提示 {s.Hints} 次   最佳 {s.Best} 次":string.Join(" ",active.Cells.Select(c=>s.Ink.GetValueOrDefault(c,'_')));
        Message.Text=note??(done?"点击线索可在字格中复习单词":s.Ink.Count==p.Key.Count?"还有拼写错误，点右侧检查":"点选线索或方格，再输入英文");
        SaveInfo.Text=storage!=""?storage:$"本关提示 {s.Hints} 次   ·   进度自动保存"+(s.Best!=null?$"   ·   最佳 {s.Best} 次":"");
        Hint.IsEnabled=!done;Reset.IsEnabled=s.Ink.Count>0;
        Action.Content=done?(book.Completed==5000?"回到第一关":"继续闯关"):"检查拼写";
        Guide.Text=done?"重练会保留最佳成绩":active.Clue.EndsWith(')')?"括号标注词长，连写字母，省略空格和标点":"键盘输入英文字母   ·   Tab 换词   ·   空格换向";
        if(done)
        {
            Message.Text="已通关，可点右侧线索回顾答案";
            foreach(int pos in active.Cells)tiles[pos].Tile.Background=Paint("#cce5ff");
            rows[s.WordIndex].Button.Background=Light;
            Preview.Text=$"{active.Answer}   ·   {active.Clue}";
            Preview.FontSize=14;
        }
        else Preview.FontSize=17;
        Surface.Focus();
        rows[s.WordIndex].Button.BringIntoView();
        PromptScroll.ScrollToTop();PreviewScroll.ScrollToTop();
        if(!overview && (Pan.ScrollableWidth>0 || Pan.ScrollableHeight>0))
            tiles[game.Cursor].Tile.BringIntoView();
    }
    bool overview;
    void ToggleZoom(object sender,RoutedEventArgs e)
    {
        overview=!overview;FitBoard();Pan.UpdateLayout();
        if(!overview)tiles[game.Cursor].Tile.BringIntoView();
        Surface.Focus();
    }
    void Fit(object sender,SizeChangedEventArgs e)=>FitBoard();
    void FitBoard()
    {
        if(game==null || BoardScale==null)return;
        double availableW=Viewport.ActualWidth, availableH=Viewport.ActualHeight;
        var p=game.Board;
        double scale=Math.Min(availableW/p.Width,availableH/p.Height);
        Zoom.Visibility=scale<25?Visibility.Visible:Visibility.Collapsed;
        Zoom.Content=overview?"放大":"看全图";
        if(scale<25 && !overview)scale=Math.Max(25,Math.Min((availableW-18)/p.Width,(availableH-18)/p.Height));
        BoardScale.Width=Math.Floor(scale*p.Width);
        BoardScale.Height=Math.Floor(scale*p.Height);
    }
    void Prev(object sender,RoutedEventArgs e){if(book.Current>0)Open(book.Current-1);}
    void NextBoard(object sender,RoutedEventArgs e){if(book.Current+1<Puzzle.All.Length)Open(book.Current+1);}
    void Unfinished(object sender,RoutedEventArgs e)
    {
        int n=Puzzle.All.Length;
        Open(Enumerable.Range(1,n).Select(i=>(book.Current+i)%n).FirstOrDefault(i=>!book.Boards[i].Earned));
    }
    void Find(object sender,RoutedEventArgs e)
    {
        string q=Query.Text.Trim();
        if(int.TryParse(q,out int i) && i>=1 && i<=Puzzle.All.Length){Open(i-1);return;}
        string k=new(q.Normalize(System.Text.NormalizationForm.FormD).ToUpperInvariant().Where(char.IsAsciiLetter).ToArray());
        if(k.Length>=2 && Puzzle.Index.TryGetValue(k,out int id))
        {
            Open(id);game.Select(game.Board.Words.First(w=>w.Answer==k));Refresh("已定位到该词的首个关卡");return;
        }
        Message.Text="请输入有效关号或已收录的英文词";
        Query.Focus();Query.SelectAll();
    }
    void Restart(object sender,RoutedEventArgs e){PlayArea.IsEnabled=false;Shade.Visibility=Visibility.Visible;Surface.Focus();}
    void Dismiss(object sender,RoutedEventArgs e){PlayArea.IsEnabled=true;Shade.Visibility=Visibility.Collapsed;Surface.Focus();}
    void Confirm(object sender,RoutedEventArgs e){game.Restart();Dismiss(sender,e);Refresh();}
    void Reveal(object sender,RoutedEventArgs e){if(game.Hint() is Word w)book.Mark(w);Refresh("已补入一格，单词已收录到错词本");}
    void Check(object sender,RoutedEventArgs e)
    {
        if(game.Done)
        {
            Unfinished(sender,e);
            return;
        }
        game.Check();
        foreach(var w in game.Board.Words.Where(w=>w.Cells.Any(game.Errors.Contains)))book.Mark(w);
        int missing=game.Board.Key.Count-game.State.Ink.Count;
        Refresh(game.Errors.Count>0?$"已标出 {game.Errors.Count} 个错字，重新输入即可":$"已填字母无误，还差 {missing} 格");
    }
    void OnKey(object sender,KeyEventArgs e)
    {
        if(Query.IsKeyboardFocusWithin)
        {
            if(e.Key==Key.Enter){Find(sender,e);e.Handled=true;}
            else if(e.Key==Key.Escape){Query.Clear();Surface.Focus();e.Handled=true;}
            return;
        }
        if(ReviewPane.Visibility==Visibility.Visible)
        {
            ReviewKey(e);return;
        }
        if(Shade.Visibility==Visibility.Visible)
        {
            if(e.Key==Key.Escape)Dismiss(sender,e);
            return;
        }
        if((Keyboard.Modifiers&(ModifierKeys.Alt|ModifierKeys.Control|ModifierKeys.Windows))!=0)return;
        if(e.Key is >=Key.A and <=Key.Z)game.Type((char)('A'+(e.Key-Key.A)));
        else switch(e.Key)
        {
            case Key.PageDown:NextBoard(sender,e);e.Handled=true;return;
            case Key.PageUp:Prev(sender,e);e.Handled=true;return;
            case Key.Right:game.Move(1);break;
            case Key.Left:game.Move(-1);break;
            case Key.Up:game.Move(-Puzzle.Stride);break;
            case Key.Down:game.Move(Puzzle.Stride);break;
            case Key.Space:game.Pick(game.Cursor);break;
            case Key.Back:case Key.Delete:game.Erase(e.Key==Key.Back);break;
            case Key.Tab:game.Next(Keyboard.Modifiers.HasFlag(ModifierKeys.Shift)?-1:1);break;
            case Key.Enter:Check(sender,e);e.Handled=true;return;
            default:return;
        }
        e.Handled=true;Refresh();
    }
}

