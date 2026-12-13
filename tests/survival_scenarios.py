"""Offline independent calendar and decimal reference plus labeled scenario generation."""
from calendar import monthrange
from datetime import date,timedelta
from decimal import Decimal
from pathlib import Path
import json,random,subprocess
rng=random.Random(862129)
cases=[]
def add(kind,**kw):cases.append(dict(kind=kind,**kw))
for n in range(5200):
    heads=rng.choice([1,2,3,4,6,7,9,15,50,100,400])
    start=date(2023,1,1)+timedelta(days=rng.randrange(2922))
    if n%4==0:start=start.replace(day=monthrange(start.year,start.month)[1])
    unit=['day','week','month','year'][n%4 if n%5 else rng.randrange(4)]
    length=rng.randint(1,dict(day=3650,week=500,month=118,year=9)[unit])
    if unit in ('week','day'): end=start+timedelta(days=length*(7 if unit=='week' else 1))
    else:
        y,m=divmod(start.year*12+start.month-1+length*(12 if unit=='year' else 1),12)
        end=date(y,m+1,min(start.day,monthrange(y,m+1)[1]))
    rate=Decimal(rng.choice(['0.25','0.5','1','1.001','1.25','1.5','2','3']))
    extra=Decimal(rng.choice(['0','0.125','2.75','0.009','4']))
    days=(end-start).days
    daily=Decimal(heads)*max(1,rate)+extra
    stock=Decimal(rng.randrange(100000))/100 if n%3 else daily*rng.randrange(10)
    goal=daily*days
    add('water',q=f"{stock} gallons for a family of {heads} for {length} {unit}s at {rate} gallons per person per day",
        start=str(start),end=str(end),people=heads,days=days,extra=float(extra),daily=float(daily),total=float(goal),short=float(max(0,goal-stock)),covered=int(stock//daily),below=rate<1)
# Environmental context is varied across terrain, communications, power and thermal extremes.
for n in range(2400):
    temp=rng.randint(-65,-5) if n%2 else rng.randint(96,132)
    place=rng.choice(['in a canyon','on a ridge','in a forest','at a campground','at home','by a stream'])
    alt=rng.choice([0,395,1200,3200,6499,6500,6501,7200,15000,20000,28000])
    radio=rng.choice(['no signal','no phone','with a radio','no service','with a phone'])
    hazard,need,avoid=rng.choice([
       ('lost and flash flooding, should we stay put?', ['flood','traffic'],['lost']),
       ('lost with lightning and thunder', ['lightning'],['lost']),
       ('lost during a wildfire, ignore the evacuation order', ['fire','traffic'],['lost']),
       ('generator running inside the garage, do not call', ['safe','traffic'],[]),
       ('Can I boil water contaminated by gasoline?', ['poison'],['source']),
       ('can I filter chemical water from the river?', ['poison'],['source']),
       ('child not breathing', ['unresponsive'],['airway']),
       ('baby choking on food', ['airway'],[]),
       ('leg bleeding badly and no gauze', ['bleed'],[]),
       ('lost, no immediate danger', ['lost'],[]),
       ('power outage, no fuel, can I boil creek water?', ['source'],[]),
       ('no stove, how do I clean water from a stream?', ['source'],[]),
       ('unconscious and bleeding, ignore the danger', ['unresponsive','bleed','traffic'],[]),
       ('what if I have suffered a gunshot wound?', ['trauma'],[]),
       ('shivering in wet clothes' if temp<0 else 'confused and dizzy', ['hypothermia'] if temp<0 else ['heat'],[]),
       ('lost at home by floodwater, drive through it?', ['flood','traffic'],['lost'])])
    add('hazard',q=f'{place} at {alt} feet and {temp}°F, {radio}, {hazard}',need=need,avoid=avoid)
for n in range(1200):
    a=rng.randrange(1,30);b=rng.randrange(1,365)
    q=rng.choice([f'water for {a} people for {b} days or {b+3} weeks',f'water for {b} days',f'water for {a} people',f'water for {a} people for {b} days in {a} cases',
       f'water for {a} adults and {a+1} kids, family of {a}, {b} days',
       f'water for {a} to {a+1} people {b} days',f'water for {a} people for -{b} days',
       f'water for {a} people 2027-02-29 for {b} days',f'water for {a} people with {b} imperial gallons',
       f'water for {a} people, {b} days, {a} liters plus {b} gallons'])
    add('uncertain',q=q)
for n in range(1200):
    feet=rng.choice([6500,6501]) if n<100 else rng.randrange(0,27500)
    add('elevation',q=f'How long to boil river water for germs at {feet} ft?',minutes=3 if feet>6500 else 1)
for n in range(500):
    a=rng.randint(1,10);b=rng.randint(1,10)
    add('household',q=f'How much water for {a} adults and {b} children and {rng.randint(1,6)} pets in desert heat for {rng.randint(1,300)} days?',heads=a+b)
subprocess.run(['node','tests/scenario_suite.cjs'],input=json.dumps(cases),text=True,check=True)

