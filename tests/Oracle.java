package tests;

import java.util.*;
import logic.*;
import shapes.*;

/** Expected values use only integers, strings and immutable lists. No Shape operations in reference transitions. */
public class Oracle {
    record XY(int x,int y) {
        Pt point() { return new Pt(x,y); }
    }
    record Value(int kind,List<XY> pts,int color,boolean fill,String label,int size) {
        Shape make() {
            var p=pts.stream().map(XY::point).toList();
            return switch(kind) {
                case 0 -> new Line(p.get(0),p.get(1),color);
                case 1 -> new Rectangle(p.get(0),p.get(1),color,fill);
                case 2 -> new Circle(p.get(0),p.get(1),color,fill);
                case 3 -> new Text(p.get(0),p.get(1),color,size,label);
                default -> new Polygon(p,color,fill);
            };
        }
        Value shift(int dx,int dy) {
            return new Value(kind,pts.stream().map(p->new XY(p.x+dx,p.y+dy)).toList(),color,fill,label,size);
        }
        Value style(int rgb,boolean f) {
            return new Value(kind,pts,rgb,f && kind!=0 && kind!=3,label,size);
        }
        void compare(Shape actual) {
            require(actual.getClass()==List.of(Line.class,Rectangle.class,Circle.class,Text.class,Polygon.class).get(kind));
            require(actual.rgb()==color && actual.filled()==fill && actual.points().size()==pts.size());
            for(int i=0;i<pts.size();i++){
                var p=actual.points().get(i);
                require(p.x()==pts.get(i).x && p.y()==pts.get(i).y);
            }
            if (actual instanceof Text t) require(t.value().equals(label) && t.size()==size);
        }
    }
    record Node(long v,List<Value> values) {}
    static int seed,step,total,edits;
    static void require(boolean ok) {
        if(!ok) throw new AssertionError("seed "+seed+" step "+step);
    }
    static void checkDiff(Diff diff, Node before,Node after) {
        require(diff.from()==before.v && diff.to()==after.v && !diff.changes().isEmpty());
        var replay = new ArrayList<>(before.values);
        int prev=-1,removed=0;
        for(var change:diff.changes()){
            int i=change.index();
            require(i>prev); prev=i;
            if(change.before()!=null)before.values.get(i).compare(change.before());
            if(change.after()!=null)after.values.get(i).compare(change.after());
            if(change.after()==null) {
                require(change.before()!=null);
                replay.remove(i-removed++);
            } else if(change.before()==null) replay.add(i,after.values.get(i));
            else {
                require(!before.values.get(i).equals(after.values.get(i)));
                replay.set(i,after.values.get(i));
            }
        }
        require(replay.equals(after.values));
    }
    static void run(){
        var random=new Random(seed);
        var done=new ArrayDeque<Node>();
        var redo=new ArrayDeque<Node>();
        Node current=new Node(0,List.of());
        long id=0;
        var d=new Drawing(500,380);
        List<Diff> events=new ArrayList<>();
        d.subscribe(events::add);
        for(step=0;step<5000;step++){
            events.clear();
            Node prev=current;
            var v=new ArrayList<>(current.values);
            var group=new ArrayList<Integer>();
            for(int i=v.size()-1;i>=0;i--) if(random.nextBoolean())group.add(i);
            int op=random.nextInt(8);
            if(op==0){
                if(!done.isEmpty()){redo.push(current);current=done.pop();}
                d.undo();
            } else if(op==1){
                if(!redo.isEmpty()){done.push(current);current=redo.pop();}
                d.redo();
            } else {
                int rgb=0xff000000|step;
                boolean fill=random.nextBoolean();
                switch(op) {
                    case 2,3 -> {
                        int k=random.nextInt(5),x=step%80,y=25+step%70;
                        var pts=List.of(new XY(x,y),new XY(x+32,y-18));
                        if(k==4)pts=List.of(pts.get(0),pts.get(1),new XY(x+8,y+16));
                        var value=new Value(k,pts,rgb,fill && k!=0 && k!=3,"v;"+step,18);
                        v.add(value);d.add(value.make());
                    }
                    case 4 -> { for(int i:group)v.remove(i);d.delete(group); }
                    case 5,6 -> {
                        int dx=random.nextInt(7)-3,dy=random.nextInt(7)-3;
                        for(int i:group)v.set(i,v.get(i).shift(dx,dy));
                        d.move(group,new Shift(dx, dy));
                    }
                    case 7 -> {
                        for(int i:group)v.set(i,v.get(i).style(rgb,fill));
                        d.style(group,rgb,fill);
                    }
                }
                if(!v.equals(prev.values)){
                    done.push(prev); redo.clear(); current=new Node(++id,List.copyOf(v));edits++;
                }
            }
            require(d.version()==current.v && d.size()==current.values.size());
            require(d.canUndo()==!done.isEmpty() && d.canRedo()==!redo.isEmpty());
            for(int i=0;i<d.size();i++)current.values.get(i).compare(d.get(i));
            require(events.size()==(current==prev?0:1));
            if(!events.isEmpty()){checkDiff(events.get(0),prev,current);total++;}
        }
    }
    public static void main(String[] args){
        for(seed=0;seed<10;seed++)run();
        System.out.println("Oracle PASS 10 x 5000 steps, "+edits+" edits, "+total+" diffs, 5 types");
    }
}
