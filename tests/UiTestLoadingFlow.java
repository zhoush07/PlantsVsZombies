import java.util.concurrent.*; import java.util.concurrent.atomic.*; import javax.swing.*;
public class UiTestLoadingFlow {
 public static void main(String[] a)throws Exception{
  CountDownLatch done=new CountDownLatch(1); AtomicReference<GameController> ref=new AtomicReference<>();
  LoadingPanel p=new LoadingPanel(()->{SwingUtilities.invokeLater(()->{ref.set(new GameController());done.countDown();});},180);
  p.setSize(1120,650); p.start();
  if(!done.await(4,TimeUnit.SECONDS)) throw new RuntimeException("controller not created after loading");
  GameController c=ref.get(); if(c==null||c.getComponentCount()==0) throw new RuntimeException("controller/menu missing");
  System.out.println("LOADING ? MENU FLOW OK, first component="+c.getComponent(0).getClass().getSimpleName());
 }
}
