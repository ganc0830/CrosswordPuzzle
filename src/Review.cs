using System.Windows;
using System.Windows.Input;
namespace CrosswordPuzzle;

public partial class MainWindow
{
    readonly Notebook alphabet=new();
    bool letters;
    Notebook Queue=>letters?alphabet:book;
    void Letters(object sender,RoutedEventArgs e)
    {
        letters=true;
        if(alphabet.Review.Count==0)
            alphabet.Review="ABCDEFGHIJKLMNOPQRSTUVWXYZ".Select(c=>c.ToString()).OrderBy(_=>Random.Shared.Next()).ToList();
        BeginReview();
    }
    string guess="";
    bool shown;
    void ReviewOpen(object sender,RoutedEventArgs e)
    {
        letters=false;
        BeginReview();
    }
    void BeginReview()
    {
        ReviewTitle.Text=letters?"字母练习":"错词本";
        ReviewInfo.Text=letters?"根据英文提示输入一个字母，按回车核对。本轮进度保留到退出游戏。":"检查时拼错的词、使用提示的词会自动收录。独立拼对后移出。";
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
        bool empty=Queue.Review.Count==0;
        ReviewOps.Visibility=empty?Visibility.Collapsed:Visibility.Visible;
        ReviewStatus.Text=storage!=""?storage:result??(empty?"按 Esc 返回字格。":"键盘输入英文字母，按回车核对。");
        if(empty)
        {
            ReviewMeta.Text="待复习  0";
            ReviewClue.Text=letters?"26 个字母全部完成！":"暂时没有需要复习的单词";
            ReviewInput.Text="继续闯关吧";
            return;
        }
        var term=Queue.Review[0];
        if(letters)
        {
            ReviewMeta.Text=$"字母练习   /   还剩 {Queue.Review.Count} 题";
            int n=term[0]-'A'+1;
            ReviewClue.Text=$"Which letter is number {n} in the English alphabet?";
            Echo();return;
        }
        int i=Puzzle.Index[term];
        var puzzle=Puzzle.All[i];
        ReviewMeta.Text=$"{Puzzle.Levels[i/Puzzle.PerLevel]}   /   {puzzle.Title}    ·    待复习 {Queue.Review.Count} 词";
        ReviewClue.Text=puzzle.Words.First(w=>w.Answer==term).Clue;
        Echo();
    }
    void Echo()=>ReviewInput.Text=string.Join(" ",guess.PadRight(Queue.Review[0].Length,'_').ToCharArray());
    void Skip(object sender,RoutedEventArgs e){Queue.Later();Card();}
    void ShowAnswer(object sender,RoutedEventArgs e)
    {
        if(Queue.Review.Count==0)return;
        ReviewInput.Text=Queue.Review[0];shown=true;
        ReviewStatus.Text="按回车遮住答案，再试一次。本词仍会保留。";
        Surface.Focus();
    }
    void Submit(object sender,RoutedEventArgs e)
    {
        if(shown){Skip(sender,e);return;}
        if(Queue.Recall(guess))Card(letters?$"答对了！{guess}":$"拼对了！{guess} 已移出错词本。");
        else
        {
            ReviewStatus.Text="再试试，退格可修改，按 Delete 可清空。";
            Surface.Focus();
        }
    }
    void ReviewKey(KeyEventArgs e)
    {
        if(e.Key==Key.Escape){ReviewClose(this,e);e.Handled=true;return;}
        if(Queue.Review.Count==0)return;
        if(e.Key==Key.Enter)Submit(this,e);
        else if(shown)return;
        else if(e.Key is >=Key.A and <=Key.Z && guess.Length<Queue.Review[0].Length)guess+=(char)('A'+(e.Key-Key.A));
        else if(e.Key==Key.Back && guess.Length>0)guess=guess[..^1];
        else if(e.Key==Key.Delete)guess="";
        else return;
        if(Queue.Review.Count>0 && !shown)Echo();
        e.Handled=true;
    }
}

