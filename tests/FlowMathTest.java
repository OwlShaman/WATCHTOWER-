package org.watchtower.alert;
public class FlowMathTest {
    static void test(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] args){
        FlowMath.Grid g=new FlowMath.Grid(0);
        FlowMath.Vector v=new FlowMath.Vector();
        g.put(0,8,270,15);test(g.sample(0,0,v)&&v.x>7.99&&Math.abs(v.y)<.001,"westerly moves east");
        test(!g.sample(.01,.01,v),"gaps remain gaps");
        g.put(48,11,0,17);test(g.sample(1,1,v)&&v.y==11,"north moves south");
        g.put(1,8,90,13);test(g.sample(1.0/12,0,v)&&Double.isNaN(v.from()),"opposing winds cancel");
        g.put(0,10,350,16);g.put(1,10,10,14);test(g.sample(1.0/12,0,v)&&v.y>9.8&&v.gust==15,"circular mean");
        test(!g.sample(1.1,0,v),"no extrapolation");
        g.put(6,Double.NaN,3,4);test(!g.sample(1,0,v),"invalid observation");
        FlowMath.Grid small=new FlowMath.Grid(0,3);
        for(int i=0;i<9;i++)small.put(i,10+i,270,25);
        test(small.sample(.5,.5,v)&&v.speed()==14&&small.sample(.75,.75,v)&&v.speed()==16,"coarse field centers and edges");
        FlowMath.Box b=new FlowMath.Box(179,-45,12);
        test(b.wraps()&&Math.abs(b.u(-179)-2.0/3)<.000001&&b.fits(-179,-45,7,7),"date line");
        test(!b.fits(120,-40,7,7)&&!b.fits(179,-45,1,1),"reject unrelated viewport or wrong scale");
        for(double lat:new double[]{-80,-5,0,44.05,80})test(Math.abs(FlowMath.latitude(FlowMath.mercator(lat))-lat)<.00001,"projection");
        test(!FlowMath.recent(10000,400000,60000)&&!FlowMath.recent(900000,10000,60000),"stale or future");
        System.out.println("FlowMathTest passed");
    }
}
