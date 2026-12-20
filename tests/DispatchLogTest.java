package org.watchtower.alert;
class DispatchLogTest {
 public static void main(String[] args){
 long now=java.time.Instant.parse("2026-12-20T01:00:00Z").toEpochMilli();
 String row="<tr><td></td><td>12/19/2026 02:27:26 PM</td><td></td><td>GSW</td><td>DIS</td><td>26298934</td><td>MAIN</td><td>1</td></tr>";
 for(boolean sp:new boolean[]{false,true}){
 String r=sp?row.replace("DIS","unit</td><td>DIS"):row;
 var call=DispatchLog.parse(r,sp,now).get(0);
 if(!call[3].equals("MAIN")||!call[4].equals("DIS"))throw new Error();
 for(String type:new String[]{"Shots Fired","Stabbing","Structure Fire","Injury Crash","Gunshot wound"})
 if(DispatchLog.parse(r.replace("GSW",type),sp,now).size()!=1)throw new Error();
 if(!DispatchLog.parse(r.replace("GSW","Theft"),sp,now).isEmpty()||!DispatchLog.parse(r,sp,now+7200000).isEmpty())throw new Error();
 }
 try{DispatchLog.parse("bad",false,now);throw new Error();}catch(IllegalArgumentException ok){}
 System.out.println("Dispatch fixtures passed");
 }
}
