// Summaries for civilian use. All procedures remain pending independent clinical review.
const evidence={
 conflict:['ICRC • First aid in armed conflicts and other violence','https://www.icrc.org/en/publication/0870-first-aid-armed-conflicts-and-other-situations-violence'],
 chemical:['CDC • Chemical emergencies','https://www.cdc.gov/chemical-emergencies/response/'],
 illness:['CDC • Respiratory illness prevention','https://www.cdc.gov/respiratory-viruses/prevention/'],
 access:['FEMA • Accessible emergency planning','https://www.ready.gov/sites/default/files/2020-03/preparing-makes-sense-for-people-with-disabilities_0.pdf'],
 outage:['FEMA • Power outages','https://www.ready.gov/sites/default/files/2024-08/ready.gov_power-outage_info-sheet.pdf'],
 camp:['NPS • Choosing a campsite','https://www.nps.gov/subjects/camping/finding-and-setting-up-a-campsite.htm'],
 waste:['NPS • Leave No Trace','https://www.nps.gov/articles/leave-no-trace-seven-principles.htm'],
 medical:['American Red Cross • First aid','https://www.redcross.org/take-a-class/first-aid/performing-first-aid/first-aid-steps'],
 march:['Joint Trauma System • Care during transport (professional reference)','https://jts.health.mil/assets/docs/cpgs/En_Route_Care_Patient_Packaging_21_Aug_2024_ID97.pdf'],
 tq:['American Red Cross • Tourniquets','https://www.redcross.org/take-a-class/resources/articles/how-to-apply-a-tourniquet'],
 pack:['ACS • STOP THE BLEED','https://www.stopthebleed.org/media/pkpnanvp/acs-stop-the-bleed-version-30-instructor-guide.pdf'],
 blast:['CDC • Blast injuries','https://stacks.cdc.gov/view/cdc/21571'],
 brain:['CDC • HEADS UP','https://www.cdc.gov/heads-up/signs-symptoms/index.html'],
 shock:['American Red Cross • Shock','https://www.redcross.org/take-a-class/resources/learn-first-aid/shock'],
 crush:['MedlinePlus • Crush injury','https://medlineplus.gov/ency/article/000024.htm'],
 bone:['MedlinePlus • Fractures','https://medlineplus.gov/ency/article/000001.htm'],
 dry:['MedlinePlus • Dehydration','https://medlineplus.gov/ency/article/000982.htm'],
 fridge:['University of Minnesota Extension • Canning','https://extension.umn.edu/food/preparing/cooking-at-home/food-preservation/canning'],
 quake:['American Red Cross • Earthquakes','https://www.redcross.org/get-help/how-to-prepare-for-emergencies/types-of-emergencies/earthquake.html']
};
const advanced=[
 ['march','Trauma priorities • MARCH','multiple casualties triage massive hemorrhage assessment airway breathing circulation hypothermia head injury','Scene safety and emergency help come first. This memory aid is for reporting findings. Do not delay CPR or bleeding control.',[
 'M • Identify immediately life-threatening bleeding. Send someone to call for help and bring supplies. Delegate direct pressure if another helper is present.',
 'A and R • Report whether the person responds and breathes normally. If unresponsive with absent or abnormal breathing, start CPR and use an AED as directed.',
 'C • Recheck for continued bleeding and shock. H • Prevent heat loss, protect against the cold ground and report head injury or a change in awareness.',
 'Report each casualty separately. Give the number affected, urgent symptoms and access barriers. Follow dispatcher priorities. Airway devices, invasive procedures and formal triage decisions require trained responders.'],'aid'],
 ['tq','Life-threatening limb bleeding','tourniquet severe bleeding extremity hemorrhage','Call emergency services. Apply firm, continuous pressure while a commercial tourniquet is obtained. Use only for life-threatening arm or leg bleeding.',[
 'If trained or directed, position it 2–3 inches above the wound toward the torso, clear of the wound and joints. Follow its instructions.',
 'Tighten until bleeding stops. Secure the device. Note the time. Do not loosen it or cover it up.',
 'Keep checking for bleeding. Report continued bleeding immediately to the dispatcher. Keep the person warm and transfer care urgently.'],'pressure'],
 ['pack','Wound packing • trained helpers','deep wound pressure gauze packing hemorrhage','Use firm direct pressure and summon emergency help. Packing is for trained helpers with a suitable deep, compressible external wound.',[
 'If trained, expose the source. Do not pack the chest, abdomen or eye, or push an object deeper. Never remove an embedded object.',
 'Use gauze to fill an appropriate wound from the bleeding point while maintaining pressure, then hold firm continuous pressure on top. Follow product and dispatcher instructions.',
 'Without packing training, continue external pressure with gauze or a clean cloth. Report persistent bleeding and changes in breathing.'],'pressure'],
 ['blast','After a blast','explosion blast trauma ringing ears breathing internal injury','Get to safety and request emergency medical assessment. Serious internal injury can be hidden.',[
 'Report breathing trouble, coughing blood, chest or abdominal pain, hearing change, burns and confusion. Symptoms may emerge later.',
 'Watch responsiveness and breathing. Avoid moving anyone with possible spine injury unless immediate safety or lifesaving care requires it. Tell responders when the blast occurred.'],'aid'],
 ['brain','Head injury warning signs','concussion TBI traumatic brain injury head hit fall','Seek emergency help for worsening headache, repeated vomiting, seizures, increasing confusion, weakness, unequal pupils or trouble waking.',[
 'Stop activity and prevent another injury. Keep the person still unless danger or lifesaving care requires movement. Check breathing.',
 'Record changes and time of injury. In a small child, report unusual crying, feeding or behavior. Arrange clinical assessment even if symptoms improve.'],'aid'],
 ['shock','Possible shock after injury','clammy shock pale rapid weak pulse','Call emergency services. Look for pale or clammy skin, rapid breathing and changes in alertness.',[
 'Address severe bleeding. Let the person lie down if comfortable and safe. Avoid moving a suspected spine injury. Protect against chilling or overheating.',
 'Do not give food or drinks. Stay with them and watch breathing until help takes over.'],'aid'],
 ['bone','Suspected fracture','broken bone fractured bone deformity','Keep the injured area still and get medical help. Never try to straighten a limb.',[
 'Call for emergency help for severe injury, an open fracture, loss of feeling or suspected head, neck or back injury.',
 'Support the limb in the position found. Cover open wounds without pressing on exposed bone. Watch for cold, numb or discolored fingers or toes and report changes.'],'aid'],
 ['crush','Crush injury or entrapment','pinned under rubble compressed trapped limb','Request rescue and emergency medical help immediately. Unstable debris can injure rescuers too.',[
 'Report what is pinning the person and for how long. Do not enter an unstable structure. Leave complex lifting and release to rescue professionals.',
 'If safely reachable, check breathing, address visible severe bleeding and protect against heat loss. A person can deteriorate even after release.'],'aid'],
 ['dry','Dehydration and impaired alertness','dehydrated dry mouth fainting low urine','Confusion, fainting, inability to drink or severe symptoms need urgent emergency help.',[
 'Get out of hazardous heat or cold if safe. If fully alert, swallowing normally and without a serious injury or suspected heat stroke, offer small sips of safe water.',
 'Never force fluids. Give nothing by mouth if consciousness is impaired. Infants need age-specific medical advice. A storage calculation is never a treatment dose.'],'water'],
 ['medical','Care during a delayed rescue','monitor casualty prolonged care first aid notes infection','Keep requesting professional help. Reassess whenever the scene or the person changes.',[
 'Check for danger, responsiveness, normal breathing and life-threatening bleeding. Use gloves or a barrier when available. Clean hands before and after care.',
 'Write the time and changes in awareness, breathing, skin appearance, pain, bleeding and actions taken. Keep one record per person. Report worsening or new symptoms immediately.',
 'Protect from wet ground and weather. Arrange a safe handoff and relay changes. Never use this log to delay evacuation, improvise invasive care or calculate medication doses.'],'aid'],
 ['chemical','Suspected chemical release','toxic plume spill chemical exposure contamination','Move away from exposure if safe. Call emergency services from safety. Follow the specific instructions for the substance.',[
 'For exposure inside, leave for fresh air if a safe exit exists. For an outdoor release, follow official shelter or evacuation instructions. Do not pass through the plume.',
 'Avoid touching contaminated material. Remove affected clothing carefully without spreading residue. Seek immediate decontamination directions from responders or US Poison Control at 1-800-222-1222.',
 'Keep exposed clothing apart from people. Never mix chemicals or improvise neutralizers. Do not use potentially contaminated supplies.'],'cover'],
 ['illness','Illness in shared shelter','outbreak infection biological emergency respiratory illness','An unknown exposure cannot be identified here. Seek public health instructions specific to the incident.',[
 'For respiratory symptoms, reduce close contact, use a well-fitting mask if available and clean your hands. Improve ventilation only if outside air is safe.',
 'Separate sick and well sleeping spaces where possible. Arrange early help for vulnerable people. Severe breathing trouble needs emergency care.'],'hygiene'],
 ['conflict','Civilian safety during violence','unrest conflict invasion coup fighting gunfire','Avoid confrontation and move away from immediate danger if a safe exit is available.',[
 'Do not approach violence to investigate. If no safe exit exists, seek protection away from the violence. Summon help when safe.',
 'Keep dependents with a caregiver. Verify that any destination and route are accessible. Do not return to a dangerous area for possessions or to find someone. Use a trusted family contact.'],'exit'],
 ['access','Displacement and accessible transport','mobility wheelchair elder separated children displaced humanitarian evacuation','Account for everyone, including caregivers. Confirm an accessible destination and transport before planned travel.',[
 'List each person, essential prescriptions, mobility aids and power needs. Keep medicines and written care instructions together when safe to do so.',
 'Check open routes, fuel, step-free access and pickup assistance. If stranded, report the access barrier and number of people to emergency services.',
 'Agree on a verified meeting place and backup contact. Avoid posting children’s names and locations publicly. Ask recognized relief providers about family tracing.'],'exit'],
 ['camp','Site selection and tarp options','tarp shelter rain wind branches drainage lean to ridge line insulation improvised','Inspect the whole site before setting up. A photograph cannot clear a site.',[
 'Reject drainage channels, rockfall paths, unstable structures and trees with damaged or hanging limbs. Confirm land rules and an exit. A tarp does not protect you from lightning.',
 'A-frame • Run a line between reliable supports without damaging bark. Center the tarp, stake both long edges and leave an unobstructed entrance. Keep runoff beyond bedding.',
 'Lean-to • In mild conditions, raise one edge and anchor the opposite edge low toward the wind. If wind shifts or rain blows in, lower the pitch or move when safe.',
 'Without a tarp, seek a verified dry shelter. Put a pad or dry spare gear beneath you. Isolate wet items. Keep flames, exhaust and stoves outside.'],'tent'],
 ['waste','Water, washing and waste','toilet sanitation long term camp garbage','Keep human waste, food preparation and water collection separate. Local rules may require packing everything out.',[
 'Use provided toilets first. Carry sealable waste bags and pack out trash. Wash hands with soap and safe water after toilet use and before food preparation.',
 'Only where permitted and suitable, place a cathole at least 200 feet from water, camp and trails. Dig 6–8 inches deep and cover after use. Pack out hygiene products.',
 'For a long stay, arrange a serviced toilet or approved disposal system. Keep wash water away from streams. Never choose distances from a photo.'],'hygiene'],
 ['outage','Off-grid power budget','solar panels battery inverter electricity outage fuel devices','Prioritize life-sustaining equipment. Contact the care team and arrange backup power before it runs out.',[
 'Copy usable watt-hours and measured loads from equipment labels. Separate constant loads from occasional use. Check surge limits on the inverter.',
 'Use the energy calculator to compare demand with generation after losses. Shading and clouds can reduce charging. Keep a reserve and recheck actual use.',
 'Switch to lower loads or an accessible powered location when safe. Use only compatible chargers. Keep combustion equipment outside.'],'power'],
 ['fridge','Food storage over time','preservation canning spoilage jars long term','Use tested recipes and the correct equipment. Do not improvise processing times.',[
 'Separate damaged or questionable containers. Never taste food to test its safety. Label dates and rotate older safe stock first.',
 'Low-acid foods require a tested pressure-canning process. A general electric pressure cooker is not a substitute for a validated canner and process.',
 'If equipment, safe water or instructions are missing, use commercially shelf-stable food. Track food you can actually prepare separately.'],'food'],
 ['quake','During an earthquake','shaking earthquake aftershock','If indoors during shaking, drop, cover and hold on. Stay clear of glass.',[
 'Protect your head and neck under sturdy furniture if available. Do not rush outside during shaking. Outdoors, keep away from buildings and lines if possible.',
 'After shaking, check injuries and hazards. Expect aftershocks. Leave a damaged structure when safe. Follow coastal tsunami guidance.'],'cover']
];
for(const [id,h,keys,notice,steps,art] of advanced){
 const [agency,url]=evidence[id];
 addGuide(id,advanced.findIndex(a=>a[0]===id)<10?'First aid':'Field practice',h,keys,agency,url,notice,steps,art);
 refs['guide'+id]=[agency+' • '+h,notice,url];
}

const workshops=[
 ['hitches','Tarp lines and knots','knots tension cord tie guyline taut line two half hitches','Scouting America • BALOO p. 98','https://filestore.scouting.org/filestore/training/pdf/510-033%2817%29baloo.pdf#page=98','For light shelter loads only. Never use these instructions for climbing, restraint, rescue or supporting a person.',[
 'Check cord for fraying. Protect bark and avoid damaged or dead anchors. Keep lines visible and clear of paths.',
 'Two half hitches • Take the end around the anchor. Loop it around the standing line and through the loop you just formed. Repeat in the same direction. Dress the turns together and test gently.',
 'Adjustable taut-line • Around a stake, wrap the free end twice around the standing part inside the loop toward the stake. Finish with a half hitch outside those turns. Slide to adjust while slack, then test under light tension.',
 'Smooth or wet cord may slip. Use a compatible tensioner if the knot creeps. Recheck after rain or changes in wind.'],'tent'],
 ['polaris','Finding north with Polaris','night sky celestial navigation dipper polaris true north stars','NASA • Skywatching','https://science.nasa.gov/solar-system/skywatching/what-is-the-north-star-and-how-do-you-find-it/','A Northern Hemisphere orientation check only. Seeing north does not establish your location or a passable route.',[
 'From a safe stationary spot, find the Big Dipper. Use the two stars forming the outer wall of the bowl opposite the handle.',
 'Follow the line from the lower outer star through the upper one for about five times their separation. Look for Polaris at the end of the Little Dipper handle.',
 'The horizon below Polaris is approximately true north. Local magnetic declination affects comparison with a magnetic compass. If visibility or identification is poor, do not guess or set out on a bearing.'],'pack'],
 ['repairs','Shelter repair and improvisation','broken tarp tent tear patch duct tape rain fly pad equipment maintenance','NPS • Ten essentials','https://www.nps.gov/articles/10essentials.htm','Reduce load before attempting a temporary repair. Move to protection if the shelter is failing.',[
 'For a small tarp tear, release tension and clean and dry the fabric. Apply compatible repair tape over the tear and smooth from the center out. Check both sides and reroute tension around the repair.',
 'Keep dry clothing and sleeping gear in separate waterproof bags. If a pad leaks, isolate it from sharp ground and put dry spare material beneath you.',
 'Recheck before dark. Retire damaged safety equipment. Do not improvise repairs to pressurized fuel parts or electrical protection.'],'tent'],
 ['mealsafe','Cooking during a long outage','cooking stove fuel safe hot meal no heat ready to eat long term rotation','FoodSafety.gov • Food during power outage','https://www.foodsafety.gov/food-safety-charts/food-safety-during-power-outage','If safe heat, safe water or cold storage is unavailable, plan around sealed ready-to-eat portions.',[
 'Inventory food by what you can actually prepare. Rotate usable items by date. Keep suspect perishables out of the count. Never taste to check for spoilage.',
 'Keep an outdoor stove outside and away from openings, tents and combustibles. Follow equipment instructions and fire restrictions. Never use one for indoor heat.',
 'Measure safe water and fuel used for one meal. Multiply by meals and days in Resources. Prepare only what can be eaten promptly when refrigeration is unavailable.'],'food'],
 ['slide','Slope and rockfall warning signs','rockfall landslide cracks soil unstable slope','USGS • Landslide signs','https://www.usgs.gov/programs/landslide-hazards/what-are-signs-landslide-development-what-do-i-do-if-a-landslide-occurs','New cracks, leaning trees, sudden seepage and falling debris warrant urgent caution. Their absence cannot establish stability.',[
 'From safety, check above and below the site. Avoid debris channels and the base of unstable slopes. Do not approach to investigate or take pictures.',
 'Report moving ground or damage to authorities. Follow local evacuation instructions. If the usual path is affected, seek an alternative confirmed clear.'],'cover']
];
for(const [id,h,keys,agency,url,urgent,steps,art] of workshops){
 addGuide(id,'Field practice',h,keys,agency,url,urgent,steps,art);
 refs['guide'+id]=[agency+' • '+h,urgent,url]
}
function fieldFigure(id){
 if(!['camp','hitches','polaris','waste','outage','slide','repairs','mealsafe'].includes(id))return '';
 const name={camp:'Two ways to pitch a tarp',hitches:'Stake and tension line',polaris:'The pointer stars',waste:'Separate waste from camp',outage:'Daily energy budget',slide:'Avoid the slope below debris',repairs:'Release tension before patching',mealsafe:'Separate cooking from shelter'}[id];
 const art={
 camp:'<path d="M10 117 71 34 131 117 186 100 126 28 71 34 131 117Z M71 34V117M126 28 186 100"/><path d="M225 114 321 40 365 61 277 118Z M321 40V108M365 61V118"/><text x="52" y="146">A-frame</text><text x="268" y="146">Lean-to</text>',
 hitches:'<path d="M25 36 286 70 Q355 88 287 100L157 67M306 62l-22 68M282 126h52 M142 50q-9 29 2 24l13-23q4-5 3 5l-5 22 11-26q6-5 4 3l-5 24"/><text x="46" y="111">Adjust here</text><text x="298" y="44">Stake</text>',
 polaris:'<path d="M18 120 45 95 87 88 116 115 172 122 172 102 116 95 116 115"/><path stroke-dasharray="4 6" d="M172 100V12"/><circle cx="172" cy="12" r="5"/><circle cx="172" cy="102" r="3"/><circle cx="172" cy="122" r="3"/><text x="194" y="19">Polaris</text><text x="195" y="66">Extend 5×</text><text x="195" y="122">Outer pair</text>',
 waste:'<path d="M20 95q10-14 20 0t20 0t20 0 M20 108q10-14 20 0t20 0t20 0 M22 57l24-34 24 34z M283 91h66v21h-66Z M96 70H266 M97 62v16 M266 62v16"/><text x="110" y="57">200+ ft away</text><text x="280" y="133">Cathole</text>',
 outage:'<path d="M20 42h74v48H20Z M45 42v48 M69 42v48 M20 65h74 M101 66h38 M128 57l11 9-11 9 M147 43h80v48h-80Z M235 66h41 M266 57l10 9-10 9 M286 41h73v50h-73Z"/><text x="30" y="121">Panel</text><text x="147" y="121">Storage</text><text x="292" y="121">Loads</text>',
 slide:'<path d="M6 22H94L143 68 175 72 201 106 297 124H394 M82 24l-9 9 12 8-9 10 M161 37l15 11 11-9-15-12z M227 72l14 15 10-11-15-13z M271 87l16 16m0-16-16 16"/><text x="252" y="52">Runout</text>',
 repairs:'<path d="M28 35h334v82H28Z M166 34l19 34-14 7 44 41"/><rect x="121" y="44" width="133" height="63" rx="13" fill="#8cf3d44d"/><text x="122" y="141">Patch both sides</text>',
 mealsafe:'<path d="M20 110 70 35 123 110Z M295 70h63l-7 32h-50z M286 68h79 M315 52q-10-10 0-20 M335 52q-10-10 0-20 M145 83h118" /><text x="32" y="135">Shelter</text><text x="280" y="135">Outdoors</text>'
 };
 return '<figure style="margin:0"><svg viewBox="0 0 400 160" role="img" aria-label="'+name+'" class="pic"><rect width="400" height="160" fill="#0a1d25"/><g style="stroke:#84e6d2;stroke-width:2.5;fill:#285557;stroke-linejoin:round">'+art[id]+'</g></svg><figcaption>'+name+' · Diagram only, not to scale</figcaption></figure>'
}
