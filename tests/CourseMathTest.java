package org.watchtower.alert;
public final class CourseMathTest{
 static void check(boolean b,String name){if(!b)throw new AssertionError(name);}
 public static void main(String[] args){
  check(CourseMath.normalize(-1)==359,"negative angle");
  check(CourseMath.turn(2,358)==4,"cross north right");
  check(CourseMath.turn(358,2)==-4,"cross north left");
  check(CourseMath.turn(180,0)==-180,"reverse");
  check(CourseMath.aligned(-5)&&CourseMath.aligned(5)&&!CourseMath.aligned(5.1f)&&!CourseMath.aligned(Float.NaN),"alignment");
  check(!CourseMath.fresh(-1,100)&&!CourseMath.fresh(100,100)&&CourseMath.fresh(0,100),"freshness");
  System.out.println("CourseMathTest passed");
 }
}
