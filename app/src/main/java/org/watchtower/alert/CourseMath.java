package org.watchtower.alert;
final class CourseMath {
 static float normalize(float value){return (value%360+360)%360;}
 static float turn(float target,float heading){return (normalize(target)-normalize(heading)+540)%360-180;}
 static boolean aligned(float delta){return Float.isFinite(delta)&&Math.abs(delta)<=5;}
 static boolean fresh(long ageNanos,long maximum){return ageNanos>=0&&ageNanos<maximum;}
}
