import java.util.*;
public class QueueTiming {
    interface Q { void add(Integer x); Integer remove(); }
    static final class ShiftingQueue implements Q {
        final Integer[] a; int n;
        ShiftingQueue(int c){a=new Integer[c];}
        public void add(Integer x){if(n==a.length)throw new IllegalStateException();a[n++]=x;}
        public Integer remove(){if(n==0)throw new NoSuchElementException(); Integer x=a[0];for(int i=1;i<n;i++)a[i-1]=a[i];a[--n]=null;return x;}
    }
    static final class RingQueue implements Q {
        final Integer[] a; int n,f;
        RingQueue(int c){a=new Integer[c];}
        public void add(Integer x){if(n==a.length)throw new IllegalStateException();a[(f+n)%a.length]=x;n++;}
        public Integer remove(){if(n==0)throw new NoSuchElementException();Integer x=a[f];a[f]=null;f=(f+1)%a.length;n--;return x;}
    }
    static final class LinkedQueue implements Q {
        static class Node { Integer x; Node next; Node(Integer x){this.x=x;} }
        Node h,t;
        public void add(Integer x){Node p=new Node(x);if(t==null)h=p;else t.next=p;t=p;}
        public Integer remove(){if(h==null)throw new NoSuchElementException();Integer x=h.x;h=h.next;if(h==null)t=null;return x;}
    }
    static final class DequeQ implements Q {
        final ArrayDeque<Integer> q; DequeQ(int c){q=new ArrayDeque<>(c);}
        public void add(Integer x){q.addLast(x);} public Integer remove(){return q.removeFirst();}
    }
    static Q make(int type,int n){return switch(type){case 0->new ShiftingQueue(n);case 1->new RingQueue(n);case 2->new LinkedQueue();default->new DequeQ(n);};}
    static volatile long sink;
    static long measure(int type,Integer[] values,int repetitions,boolean alternating){
        Q q=make(type,values.length); long checksum=0;
        long start=System.nanoTime();
        for(int r=0;r<repetitions;r++){
            if(alternating){for(Integer x:values){q.add(x);Integer y=q.remove();if(y!=x)throw new AssertionError("FIFO");checksum+=y;}}
            else {for(Integer x:values)q.add(x);for(Integer x:values){Integer y=q.remove();if(y!=x)throw new AssertionError("FIFO");checksum+=y;}}
        }
        long elapsed=System.nanoTime()-start; sink=checksum;
        return elapsed;
    }
    public static void main(String[] args){
        int[] sizes={128,1024,4096}; String[] names={"ShiftingQueue","RingQueue","LinkedQueue","ArrayDeque"};
        System.out.println("workload,size,repetitions,implementation,trial,total_ns,ns_per_operation");
        for(int n:sizes){Integer[] values=new Integer[n];for(int i=0;i<n;i++)values[i]=i;int reps=Math.max(32,32768/n);
            for(boolean alt:new boolean[]{false,true}){
                for(int warm=0;warm<5;warm++)for(int j=0;j<4;j++)measure((j+warm)%4,values,reps,alt);
                for(int trial=0;trial<7;trial++)for(int j=0;j<4;j++){int type=(j+trial)%4;long ns=measure(type,values,reps,alt);System.out.printf(Locale.ROOT,"%s,%d,%d,%s,%d,%d,%.3f%n",alt?"alternate":"batch",n,reps,names[type],trial+1,ns,ns/(2.0*n*reps));}
            }
        }
    }
}
