// Offline copy of the Android field manual.
const manual=[
 [
  "Disaster response",
  "House fire",
  "Get everyone out immediately. Call 911 from outside.",
  "exit",
  "Ready.gov / FEMA",
  "https://www.ready.gov/home-fires",
  [
   "Leave using a safe exit; use stairs rather than elevators. Stay low under smoke. If a door is hot, use another exit.",
   "Close doors behind you if possible. Meet at your agreed outdoor meeting place. Never return for belongings or pets.",
   "If trapped, close the door, call for help, block smoke gaps if possible and signal from a window. If clothes catch fire, stop, drop and roll."
  ]
 ],
 [
  "Disaster response",
  "Wildfire",
  "Leave early when told to evacuate; do not wait for a visible flame front.",
  "exit",
  "Ready.gov / FEMA",
  "https://www.ready.gov/wildfires",
  [
   "Monitor evacuation notices. Take people, pets, essential medication, identification and your go-bag if immediately accessible.",
   "Follow official evacuation routes and never drive into heavy smoke or flames. Keep alternate exits in mind.",
   "If unable to evacuate safely, call emergency services and follow their directions. Return only when officials authorize it."
  ]
 ],
 [
  "Disaster response",
  "Blackout and carbon monoxide",
  "Never run generators, charcoal grills or camping stoves indoors.",
  "power",
  "Ready.gov / FEMA",
  "https://www.ready.gov/power-outages",
  [
   "Use battery lanterns. Unplug sensitive electronics and keep refrigerator and freezer doors shut. An unopened refrigerator generally stays cold about four hours.",
   "Operate generators outdoors at least 20 feet from buildings, with exhaust directed away from openings. Never connect one directly to household wiring without approved transfer equipment.",
   "Arrange backup power for essential medical equipment. If a CO alarm sounds or people develop headache, dizziness or nausea, get outside and call emergency services."
  ]
 ],
 [
  "Disaster response",
  "Earthquake",
  "Drop, cover and hold on until the shaking stops.",
  "cover",
  "Ready.gov / FEMA",
  "https://www.ready.gov/earthquakes",
  [
   "Indoors, get under sturdy furniture if nearby, shield your head and neck, and hold on. Stay away from windows; do not run outside during shaking.",
   "Outside, move away from buildings, power lines and other falling hazards. If driving, pull over safely and remain in the vehicle.",
   "Expect aftershocks. If near the coast and shaking is strong or prolonged, move to high ground as soon as shaking stops; do not wait for a tsunami warning."
  ]
 ],
 [
  "Disaster response",
  "Flood and flash flood",
  "Go to higher ground. Never enter moving floodwater.",
  "water",
  "Ready.gov / FEMA",
  "https://www.ready.gov/floods",
  [
   "Evacuate if directed. Do not walk, swim or drive through flooded roads.",
   "Avoid bridges over fast water and damaged electrical equipment. If trapped in a building, move to the highest safe level and call for rescue; avoid enclosed attics without an escape.",
   "Treat floodwater as contaminated. Use safe drinking water and wait for official clearance before returning."
  ]
 ],
 [
  "Disaster response",
  "Tornado and severe storm",
  "Get to a basement or small interior room on the lowest floor.",
  "cover",
  "Ready.gov / FEMA",
  "https://www.ready.gov/tornadoes",
  [
   "Stay away from windows. Protect your head and neck with your arms or a sturdy covering.",
   "Leave mobile homes for a designated sturdy shelter before the storm arrives. Follow official local instructions if outdoors.",
   "Wait for warnings to expire and watch for damaged lines, gas leaks and debris."
  ]
 ],
 [
  "Disaster response",
  "Emergency supply checklist",
  "Prepare supplies before disruption; adapt them for children, pets and medical needs.",
  "pack",
  "Ready.gov / FEMA",
  "https://www.ready.gov/kit",
  [
   "Store drinking water, shelf-stable food, medications, sanitation supplies and a manual can opener. Plan for at least several days.",
   "Pack flashlight, spare batteries, power bank, radio, first aid supplies, whistle, local maps, warm layers and copies of essential documents.",
   "Plan family contacts and meeting locations. Keep supplies accessible and check expiration dates regularly."
  ]
 ],
 [
  "First aid",
  "First actions and emergency assessment",
  "Ensure scene safety; call 911 for life-threatening illness or injury.",
  "aid",
  "American Red Cross",
  "https://www.redcross.org/take-a-class/first-aid/performing-first-aid/first-aid-steps",
  [
   "Check for responsiveness, normal breathing and major bleeding quickly (within 10 seconds). Use gloves when available.",
   "Send someone for an AED and emergency assistance. Follow the dispatcher. Start CPR if unresponsive and not breathing normally.",
   "Keep monitoring breathing. Avoid moving someone with a suspected spinal injury unless necessary for safety or lifesaving care."
  ]
 ],
 [
  "First aid",
  "Adult CPR and AED",
  "Unresponsive and not breathing normally or only gasping: call 911 and start CPR.",
  "cpr",
  "American Red Cross",
  "https://www.redcross.org/take-a-class/cpr/performing-cpr/cpr-steps",
  [
   "Put the adult on a firm, flat surface. Place the heel of one hand at the center of the chest, the other on top.",
   "Push hard and fast: 100–120 compressions per minute, about 2 inches deep, allowing the chest to fully rise between compressions.",
   "If trained and able, give 30 compressions followed by 2 breaths. Otherwise continue compressions. Use an AED promptly and obey its voice instructions.",
   "Continue until professionals take over, normal breathing returns, the scene becomes unsafe or you cannot continue. Children, infants and drowning require age- or situation-specific CPR; follow the dispatcher."
  ]
 ],
 [
  "First aid",
  "Severe bleeding",
  "Call 911. Apply firm, continuous direct pressure immediately.",
  "pressure",
  "American Red Cross",
  "https://www.redcross.org/take-a-class/resources/learn-first-aid/bleeding-life-threatening-external",
  [
   "Use gloves or a barrier and press a clean dressing against the wound. Keep pressing; do not repeatedly lift it to inspect the wound.",
   "For life-threatening limb bleeding, use a commercial tourniquet if trained or directed by emergency personnel. Do not remove an embedded object; press around it.",
   "Keep the person warm, watch breathing and responsiveness, and get urgent medical care."
  ]
 ],
 [
  "First aid",
  "Burns",
  "Stop exposure to the heat source if safe. Seek urgent care for serious burns.",
  "water",
  "American Red Cross",
  "https://www.redcross.org/take-a-class/resources/learn-first-aid/burns",
  [
   "Cool a thermal burn with clean, cool running water, ideally for about 20 minutes. Keep the rest of the person warm.",
   "Remove nearby jewelry or tight items before swelling, unless stuck to skin. Cover loosely with a clean nonstick dressing.",
   "No ice, butter, ointments or blister popping. Call 911 for major burns, breathing difficulty, electrical burns or suspected inhalation injury."
  ]
 ],
 [
  "First aid",
  "Choking",
  "If unable to breathe, speak or cough effectively, call 911 immediately.",
  "aid",
  "American Red Cross",
  "https://www.redcross.org/take-a-class/resources/learn-first-aid/adult-child-choking",
  [
   "If the person can cough forcefully, encourage coughing and monitor.",
   "For a conscious adult or child with severe choking, alternate 5 back blows and 5 abdominal thrusts; use chest thrusts if pregnant or abdomen cannot be encircled.",
   "For infants under one year, never use abdominal thrusts; use 5 back blows and 5 chest thrusts. Follow dispatcher instructions.",
   "If unresponsive, lower safely and begin CPR. Remove only an object you can see; never perform a blind finger sweep."
  ]
 ],
 [
  "First aid",
  "Hypothermia",
  "Confusion, severe shivering or drowsiness in cold conditions: seek emergency help.",
  "shelter",
  "National Park Service",
  "https://www.nps.gov/grsm/planyourvisit/hikingsafety.htm",
  [
   "Move out of wind and rain. Replace wet clothing with dry layers. Insulate from the ground and cover the head.",
   "Warm the trunk gently; handle the person carefully. Give warm sweet nonalcoholic fluid only if fully alert and able to swallow.",
   "Do not rub cold limbs or apply intense heat. If unresponsive or not breathing normally, follow emergency dispatcher CPR guidance."
  ]
 ],
 [
  "First aid",
  "Heat illness",
  "Confusion, collapse or altered behavior in heat may be heat stroke: call 911 and cool immediately.",
  "water",
  "National Park Service",
  "https://www.nps.gov/grsm/planyourvisit/hikingsafety.htm",
  [
   "Move into shade or a cooler place. Remove unnecessary clothing and rapidly cool with cold water, wet cloths and airflow. Cold-water immersion if safe and feasible.",
   "For mild heat exhaustion only, rest and sip water if fully alert and able to swallow.",
   "Do not give fluids to someone confused, unconscious or unable to swallow. Continue cooling while emergency assistance is arranged."
  ]
 ],
 [
  "Wilderness survival",
  "Choosing a campsite",
  "Avoid flood channels, falling trees, exposed ridges and unstable terrain.",
  "campsite",
  "National Park Service",
  "https://www.nps.gov/articles/camp-safety-before-the-trip.htm",
  [
   "Choose firm, reasonably flat, well-drained ground above flood channels. Inspect overhead limbs and dead trees; avoid sites exposed to wind or lightning.",
   "Pitch the tent or tarp, secure anchors and use a sleeping pad for ground insulation. Keep ventilation open.",
   "Store food and scented items according to local wildlife regulations. Keep cooking outside your shelter and follow local distance requirements for water and sanitation."
  ]
 ],
 [
  "Wilderness survival",
  "Emergency tarp shelter",
  "Prioritize staying dry, wind protection and insulation from the ground.",
  "tent",
  "National Park Service",
  "https://www.nps.gov/articles/10essentials.htm",
  [
   "Use a tarp, cord and stakes or suitable existing anchors. Choose a safe, well-drained site.",
   "Stretch a ridge line, drape the tarp into an A-frame, and secure both sides. Adjust the opening away from prevailing wind; maintain airflow.",
   "Place a sleeping pad or dry insulating material under your body. Keep all flames, grills and stoves outside the shelter."
  ]
 ],
 [
  "Wilderness survival",
  "Building and extinguishing a campfire",
  "Prevent a second emergency: do not light a fire in high wind or dry combustible surroundings.",
  "fire",
  "Smokey Bear / USDA Forest Service",
  "https://smokeybear.com/how-to-build-a-campfire",
  [
   "When conditions are safe and fire is necessary, use an established fire ring on cleared mineral ground. Keep water and a shovel nearby. Avoid wind, overhanging branches and fire restrictions imposed because of dangerous conditions.",
   "Gather dry tinder, small kindling and larger sticks. Use a match or lighter to ignite tinder, then feed kindling gradually. Keep the fire small and attended; never add fuel or accelerants.",
   "To extinguish, soak the embers with water, stir, soak again and verify everything is cool before leaving. If no water is available, do not start a fire."
  ]
 ],
 [
  "Wilderness survival",
  "Lost or stranded",
  "Stop, assess immediate hazards and avoid wandering farther.",
  "pack",
  "National Park Service",
  "https://www.nps.gov/articles/hiking-safety.htm",
  [
   "If possible, contact rescuers and share your last known position, route and condition. Stay where you can be located unless the spot is unsafe.",
   "Find shelter and protect against weather. Use a whistle, bright clothing or flashlight to signal. Conserve phone power.",
   "Use a map and compass only if you can identify a safe route. Do not blindly follow a straight-line bearing over hazardous terrain."
  ]
 ],
 [
  "Water and sanitation",
  "Collecting and filtering water",
  "Clear-looking water can still carry dangerous germs. Avoid suspected chemical contamination.",
  "filter",
  "CDC",
  "https://www.cdc.gov/drinking-water/prevention/water-treatment-hiking-camping-traveling.html",
  [
   "Prefer sealed drinking water. If you must collect water, avoid sources near sewage, mines, fuel spills or agricultural runoff.",
   "Let sediment settle or pass cloudy water through clean cloth. This removes particles, not all germs.",
   "Use a certified portable filter as directed. Most ordinary filters do not remove viruses; follow with boiling or an appropriate disinfectant according to its label.",
   "Keep dirty and treated containers separate. No improvised cloth, sand or charcoal filter makes water reliably safe."
  ]
 ],
 [
  "Water and sanitation",
  "Boiling drinking water",
  "Boiling kills germs, but does not remove fuel, toxic chemicals or radioactive contamination.",
  "boil",
  "CDC",
  "https://www.cdc.gov/water-emergency/about/",
  [
   "If cloudy, settle or strain the water first. Use a clean pot and safe outdoor cooking setup where required.",
   "Bring clear water to a rolling boil for one minute; above 6,500 feet, boil for three minutes.",
   "Let it cool and store in a clean, covered container. Follow local water advisories; use another source if chemical contamination is suspected."
  ]
 ],
 [
  "Water and sanitation",
  "Sanitation and hygiene",
  "Separate waste from drinking water, food and living areas.",
  "hygiene",
  "CDC",
  "https://www.cdc.gov/water-emergency/safety/",
  [
   "Wash hands with safe water and soap, particularly before preparing food and after toilet use.",
   "Use approved toilets or waste disposal methods. In the wilderness, follow land-manager sanitation rules and protect water sources.",
   "Use safe water for food, brushing teeth and washing infant feeding equipment. Follow public health instructions during a water advisory."
  ]
 ]
];
