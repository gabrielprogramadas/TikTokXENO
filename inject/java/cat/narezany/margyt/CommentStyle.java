package cat.narezany.margyt;

import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.WeakHashMap;

/** Dresses the native comment tree; adapters, accessibility, gestures and actions stay native. */
final class CommentStyle {
    private static final int WATCH=0x4d674c39;
    // Verified from the 47.2.41 comments window, not labels or coordinates on a screenshot.
    private static final int WINDOW=0x7f0a1965,HEADER_TITLE=0x7f0a7ab4,PANEL=0x7f0a2ee4;
    private static final int ROW=0x7f0a1be1,NAME=0x7f0a8a72;
    private static final WeakHashMap<View,Observer> WINDOWS=new WeakHashMap<>();
    private CommentStyle(){}
    static boolean enabled(){return Comments.isNewUiEnabled();}
    static void refresh(){for(Observer observer:new ArrayList<>(WINDOWS.values()))observer.schedule();}
    static void attach(Activity activity){
        String name=activity.getClass().getName();if(!name.endsWith(".SplashActivity") && !name.endsWith(".MainActivity"))return;
        View root=activity.getWindow().getDecorView();
        Observer observer=WINDOWS.get(root);
        if(observer==null){observer=new Observer(root);WINDOWS.put(root,observer);root.setTag(WATCH,observer);}
        observer.schedule();
    }
    private static final class Original {
        final Drawable background;final ViewOutlineProvider outline;final boolean clipped;
        Original(View view){background=view.getBackground();outline=view.getOutlineProvider();clipped=view.getClipToOutline();}
        void restore(View view){view.setBackground(background);view.setOutlineProvider(outline);view.setClipToOutline(clipped);}
    }
    private static final class Observer implements ViewTreeObserver.OnGlobalLayoutListener,ViewTreeObserver.OnScrollChangedListener,View.OnAttachStateChangeListener {
        final WeakReference<View> root;
        final WeakHashMap<View,Original> originals=new WeakHashMap<>();
        WeakReference<View> nativeWindow=new WeakReference<>(null);
        boolean queued,applying;String appearance="";
        private final Runnable applyLater=()->{queued=false;apply();};
        Observer(View view){
            root=new WeakReference<>(view);ViewTreeObserver tree=view.getViewTreeObserver();tree.addOnGlobalLayoutListener(this);tree.addOnScrollChangedListener(this);view.addOnAttachStateChangeListener(this);
        }
        @Override public void onGlobalLayout(){schedule();}
        @Override public void onScrollChanged(){schedule();}
        void schedule(){View view=root.get();if(!queued && !applying && view!=null){queued=true;view.postDelayed(applyLater,32);}}
        Original remember(View view){Original saved=originals.get(view);if(saved==null){saved=new Original(view);originals.put(view,saved);}return saved;}
        void background(View view,Drawable drawable){remember(view);if(view.getBackground()!=drawable)view.setBackground(drawable);}
        void clear(View view){if(view.getBackground()!=null && !(view.getBackground() instanceof Surface) && !(view.getBackground() instanceof ThreadLine))background(view,null);}
        void restore(){for(View view:new ArrayList<>(originals.keySet()))if(view!=null)originals.get(view).restore(view);originals.clear();}
        void apply(){
            View top=root.get();if(top==null || !top.isAttachedToWindow() || applying)return;
            applying=true;
            try{
                boolean enabled=enabled();
                Skin skin=Skin.remembered(top.getContext());
                String style=enabled+":"+skin.page+":"+skin.card+":"+Accent.colour();
                if(!style.equals(appearance)){restore();appearance=style;}
                if(!enabled)return;
                View window=nativeWindow.get();
                if(window==null || !window.isAttachedToWindow()){window=top.findViewById(WINDOW);nativeWindow=new WeakReference<>(window);}
                if(window==null || !window.isShown())return;
                View title=window.findViewById(HEADER_TITLE);if(title==null)return;
                View panel=title;
                for(int i=0;i<8 && panel!=null && panel.getId()!=PANEL;i++)panel=panel.getParent() instanceof View?(View)panel.getParent():null;
                if(panel==null || panel.getHeight()<1)return;
                if(!(panel.getBackground() instanceof Surface)){
                    background(panel,new Surface(panel,skin.card));
                    remember(panel);
                    panel.setOutlineProvider(new ViewOutlineProvider(){@Override public void getOutline(View view,Outline outline){float dp=view.getResources().getDisplayMetrics().density;outline.setRoundRect(0,0,view.getWidth(),view.getHeight()+Math.round(32*dp),28*dp);}});
                    panel.setClipToOutline(true);
                }
                dress(panel,panel,0,new int[]{1800});
            }catch(Throwable error){Diary.note("comment surface: "+error.getClass().getSimpleName());}
            finally{applying=false;}
        }
        void dress(View view,View panel,int depth,int[] budget){
            if(depth>35 || budget[0]--<=0 || view.getVisibility()!=View.VISIBLE)return;
            int id=view.getId();
            if(view!=panel && view instanceof ViewGroup && view.getWidth()>panel.getWidth()*.72f
                    && id!=ROW && !(view.getBackground() instanceof Surface))clear(view);
            if(id==ROW && view instanceof ViewGroup){
                View name=view.findViewById(NAME);
                boolean reply=name!=null && name.getLeft()>view.getWidth()*.20f;
                if(reply && !(view.getBackground() instanceof ThreadLine))background(view,new ThreadLine(view));
                else if(!reply && view.getBackground() instanceof ThreadLine)background(view,null);
            }
            // Native theme hooks exclusively own text colours, including reply-expansion links.
            if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)dress(group.getChildAt(i),panel,depth+1,budget);}
        }
        @Override public void onViewDetachedFromWindow(View view){view.removeCallbacks(applyLater);ViewTreeObserver tree=view.getViewTreeObserver();if(tree.isAlive()){tree.removeOnGlobalLayoutListener(this);tree.removeOnScrollChangedListener(this);}view.removeOnAttachStateChangeListener(this);WINDOWS.remove(view);originals.clear();}
        @Override public void onViewAttachedToWindow(View view){}
    }
    private static final class Surface extends Drawable {
        final WeakReference<View> owner;final int colour;final RectF rect=new RectF();final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Surface(View view,int colour){owner=new WeakReference<>(view);this.colour=colour|0xFF000000;}
        @Override public void draw(Canvas canvas){
            View view=owner.get();if(view==null)return;rect.set(getBounds());float dp=view.getResources().getDisplayMetrics().density;
            paint.setColor(colour);float radius=28*dp;float[] corners={radius,radius,radius,radius,0,0,0,0};
            Path path=new Path();path.addRoundRect(rect,corners,Path.Direction.CW);canvas.drawPath(path,paint);
        }
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(ColorFilter filter){}
        @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
    private static final class ThreadLine extends Drawable {
        final WeakReference<View> owner;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        ThreadLine(View view){owner=new WeakReference<>(view);}
        @Override public void draw(Canvas canvas){View view=owner.get();if(view==null)return;float dp=view.getResources().getDisplayMetrics().density;paint.setColor(0x335c8c79);paint.setStrokeWidth(dp);float x=42*dp;canvas.drawLine(x,0,x,getBounds().height(),paint);}
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(ColorFilter filter){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
