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

