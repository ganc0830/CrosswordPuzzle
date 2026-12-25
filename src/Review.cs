using System.Windows;
using System.Windows.Input;
namespace CrosswordPuzzle;

public partial class MainWindow
{
    string guess="";
    bool shown;
    void ReviewOpen(object sender,RoutedEventArgs e)
    {
        PlayArea.IsEnabled=false;
        ReviewPane.Visibility=Visibility.Visible;
        Card();
    }
    void ReviewClose(object sender,RoutedEventArgs e)
    {
        ReviewPane.Visibility=Visibility.Collapsed;
        PlayArea.IsEnabled=true;
        Refresh();
    }
    void Card(string? result=null)
    {
        guess="";shown=false;
        Surface.Focus();
        Persist();
        bool empty=book.Review.Count==0;
        ReviewOps.Visibility=empty?Visibility.Collapsed:Visibility.Visible;
        ReviewStatus.Text=storage!=""?storage:result??(empty?"按 Esc 返回字格。":"键盘输入英文字母，按回车核对。");
        if(empty)
        {
            ReviewMeta.Text="待复习  0";
            ReviewClue.Text="暂时没有需要复习的单词";
            ReviewInput.Text="继续闯关吧";
            return;
        }
        var term=book.Review[0];
        int i=Array.FindIndex(Puzzle.All,p=>p.Words.Any(w=>w.Answer==term));
        var puzzle=Puzzle.All[i];
        ReviewMeta.Text=$"{Puzzle.Levels[i/6]}   /   {puzzle.Title}    ·    待复习 {book.Review.Count} 词";
        ReviewClue.Text=puzzle.Words.First(w=>w.Answer==term).Clue;
        Echo();
    }
    void Echo()=>ReviewInput.Text=string.Join(" ",guess.PadRight(book.Review[0].Length,'_').ToCharArray());
    void Skip(object sender,RoutedEventArgs e){book.Later();Card();}
    void ShowAnswer(object sender,RoutedEventArgs e)
    {
        if(book.Review.Count==0)return;
        ReviewInput.Text=book.Review[0];shown=true;
        ReviewStatus.Text="按回车遮住答案，再试一次。本词仍会保留。";
        Surface.Focus();
    }
    void Submit(object sender,RoutedEventArgs e)
    {
        if(shown){Skip(sender,e);return;}
        if(book.Recall(guess))Card($"拼对了！{guess} 已移出错词本。");
        else
        {
            ReviewStatus.Text="再试试，退格可修改，按 Delete 可清空。";
            Surface.Focus();
        }
    }
    void ReviewKey(KeyEventArgs e)
    {
        if(e.Key==Key.Escape){ReviewClose(this,e);e.Handled=true;return;}
        if(book.Review.Count==0)return;
        if(e.Key==Key.Enter)Submit(this,e);
        else if(shown)return;
        else if(e.Key is >=Key.A and <=Key.Z && guess.Length<book.Review[0].Length)guess+=(char)('A'+(e.Key-Key.A));
        else if(e.Key==Key.Back && guess.Length>0)guess=guess[..^1];
        else if(e.Key==Key.Delete)guess="";
        else return;
        if(book.Review.Count>0 && !shown)Echo();
        e.Handled=true;
    }
}

