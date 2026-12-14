"""Independent reference using fractions and integer boundary comparisons."""
from fractions import Fraction as Q
from math import ceil,floor
import subprocess,json,random
r=random.Random(137184)
tests=[]
def emit(k,v,*rows):
    def display(item):
        if isinstance(item,int):return str(item)
        return ('%.3f'%(item/1000)).rstrip('0').rstrip('.')
    tests.append([k,v,[display(x) for x in rows]])
def up(x):return Q(ceil(x*1000))
def down(x):return Q(floor(x*1000))
for i in range(1,1001):
    a,b,c,d,e=[r.randint(1,21) for _ in range(5)]
    j=i+100
    emit('water',[a,i,1.25,c,d,j],up((Q(5*a,4)+c+d)*i),up(max(0,(Q(5*a,4)+c+d)*i-j)),j//(Q(5*a,4)+c+d))
    emit('food',[a,b,i+1050,j*50],up((i+1050)*a*b),up(max(0,(i+1050)*a*b-j*50)),j*50//(a*(i+1050)))
    emit('treatment',[a,b,i,d,e],down(min(a*b*e,i,d*e)))
    emit('fuel',[j,a,c,d],down(Q(j-a,c)),(j-a)//(c*d))
    emit('battery',[j,80,90,d,e,b],down(Q(j*72,100)),up(d*24+b*e),(j*72)//(100*(24*d+b*e)))
    emit('solar',[j,b,75,500],down(Q(j*b*3,4)),up(max(0,500-Q(j*b*3,4))))
    emit('medical',[j,b,c,d],(j-b)//c,max(0,c*d+b-j))
    emit('transport',[j,b,c,d*1000],down(Q(100*(j-b),c)),up(max(0,d*10*c+b-j)))
    emit('carry',[a,0.125,i,d],up(a+Q(i,8)),up(max(0,a+Q(i,8)-d)))
    n=(i+a-1)//a
    emit('storage',[i,a,a+2,d*10],n,up(n*(a+2)),up(max(0,n*(a+2)-10*d)))
    emit('stock',[j,b,c,d,e],*([(j-b)//(c-d)] if c>d else []),up(max(0,(c-d)*e-j+b)))
    target=Q(a*b*(100+c),100)
    emit('reserve',[a,b,c,i],up(target),up(max(0,target-i)))
    emit('cooking',[a,i,0.2,0.025,c,d],up(max(0,Q(a*i,5)-c)),up(max(0,Q(a*i,40)-d)))
if len(set((k,tuple(v)) for k,v,_ in tests))!=13000:raise ValueError('duplicate')
subprocess.run(['node','tests/compound.cjs'],input=json.dumps(tests),text=True,check=True)
