package app.tune;
public class LinksTest {
 public static void main(String[] args) {
    String id = "x-Y_a1B23c4";
    for (String prefix : new String[]{"https://youtu.be/","https://music.youtube.com/watch?v=","youtube.com/shorts/","https://m.youtube.com/watch?list=foo&v="})
        if (!("https://www.youtube.com/watch?v="+id).equals(Links.normalize(prefix+id+"&list=123"))) throw new AssertionError();
    for (String bad : new String[]{"","https://fake.youtube.com/watch?v="+id,"https://youtu.be/"+id+"X","--version","youtube.com/playlist?list="+id})
        if (Links.normalize(bad)!=null) throw new AssertionError();
    System.out.println("9 URL checks passed");
 }
}
