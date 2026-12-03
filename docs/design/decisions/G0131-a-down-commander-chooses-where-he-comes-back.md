# G0131: A down commander chooses where he comes back

**Status.** accepted

**Trigger.** Where a commander comes back; what his move input does while he is down or waiting; whether he comes back
without a press; what the view does while he is down or gone; anything new over his **return point**.

**Enforced by.** `ReturnTest` - `.choosesNothingForTheFirstPartOfHisBleedOut`, `.opensHisChoiceWhenHisWindowOpens`,
`.choosesTheCandidateNearestWhereHeLies`, `.breaksATieByTheOrderThePointsWereTaken`,
`.stepsWestToEastAndWrapsRound`, `.stepsOnlyOnAPressOfHisMove`, `.offersEveryTakenPointHeldAfterwardsIncluded`,
`.offersTheSpawnAreaOnlyWhileNoPointIsTaken`, `.neverOffersTheSpawnAreaOnceAPointIsTaken`,
`.movesHisChoiceOffTheSpawnAreaOnceAPointIsTaken`,
`.dropsHisChoiceWhenAFriendStabilisesHim`, `.bringsHimBackAtThePlaceHeChose`, `.locksThePlaceHeConfirmed`,
`.waitsForHisPressOnceHisBleedOutHasRunOut`, `.countsAPressInsideHisWindowAsConsent`,
`.bringsHimBackOnTheOldTimingWithAutoRespawn`, `.opensAChoiceForACommanderKilledOutright`,
`.keepsMusteringAtTheRallyPoint`, `.stillLosesTheLevelWithHimWaitingUnconfirmed`, `.carriesTheChoiceInASnapshot`;
`ReturnFramingTest`; `ReadoutWriterTest.carriesWhereHeHasChosenToComeBack`; `GraphicConfigTest.drawsTheReturnArrows`;
`ReturnArrowsTest`; `PromptsTest.promptsRedeployAtHisReturnPointWhileHeChooses`, `.promptsRedeployAtHisReturnPointWhileHeWaitsToComeBack`,
`.promptsNothingOnceHeHasConfirmedWhereHeComesBack`, `.stacksThePromptsAtOneReturnPointLowestSlotFirst`.

**Settled with Mateusz, 2026-12-03** (the feature ticket); the points under *Provisional* are the implementer's, taken
in an AFK run.

**Amends G0055** - *a returning commander comes back at the rally point*: he comes back at his **return point**. A
muster, a crate's men and a recall's payment still come onto the field at the rally point, and the recall still takes
the trooper nearest it. **Amends G0061** - *a point that holds afterwards is never the rally point*: it still never is,
but once taken it is a commander's candidate. **Amends G0109** - a commander bled out with no press waits (below).

**Constraint.**

- **The first half of his bleed-out is unchanged**: the view stays on him where he lies. When his redeploy window opens
  (G0109) his **choice** opens: the view goes to his return point and he may change it. A friend who stabilises him
  drops the choice and the view goes back to him. A commander killed outright, or finished on the ground before his
  window, has his choice opened as he dies.
- **The candidates** are every captured control point, one that holds afterwards included; the spawn area only while
  no point is taken, and then it is the one candidate (amended with Mateusz, 2026-12-03: the start is the default at
  the beginning, never an option once ground is held). A point taken while the spawn area is his unconfirmed choice
  moves it to the nearest point. Mainframes and relics are not control points and are not candidates. **The default**
  is the candidate nearest, crow-flies, to where he lies, a tie going to the point taken first.
- **Left and right** step through the candidates ordered west to east, wrapping round: a press edge of the horizontal
  part of his move input (`A`/`D`, the arrows, the left stick past `sim.commander.returnStep`). He cannot walk while
  down, and the held byte is full (G0109), so it costs no button.
- **His redeploy press confirms** the place: inside his window it also ends his bleed-out as G0109 says. Confirmed, the
  place is locked.
- **No automatic return by default**, `sim.commander.autoRespawn` (`false`): a commander whose throes and delay are over
  and who has not confirmed waits, still choosing, until he presses. A press inside the window is consent, so he comes
  back after throes and delay with no second press. With it `true`, the old timing holds, at the chosen place. The
  reserve's man is taken as before - the tick after he dies - so a paid ticket waiting on a press holds the lost verdict
  off, and an unpaid one counts as waiting.
- **Simulation state, kept per slot** on the level entity (`Returns`), written only from a tick's input and carried by a
  snapshot (pillar 7). The simulation publishes the place; the client frames it (the simulation never moves the camera).
- **The view on a shared screen**: one camera frames every local commander (pillar 4). It goes to his return point only
  while no other commander at his machine is on his feet; otherwise it stays on the fight and his panel shows the place.
- **The arrows** `<` and `>` either side of his return point, in his colour, on his own machine only, while he can still
  change it and there is more than one candidate. Not behind the PROMPTS switch: without them he cannot choose. They
  beat while he chooses - pushed outward and lit towards white in step (`graphic.returnArrows.pulseHz`, `.swing`,
  `.light`); with motion off only the colour beats.
- **The redeploy prompt** stands at his return point, above the arrows, while he chooses and has not confirmed - down
  or gone - since that is where he is looking. Behind the PROMPTS switch as every prompt is (the arrows carry the
  choice without it).

**Provisional, for review (AFK run).**

- **The word** is *return point*; `Returns` holds the slots choosing one, `ReturnPoints` answers the candidates. A
  candidate is named by the point's handle, `Handles.NOBODY` for the spawn area.
- **A confirmed place is locked.** *Turned down:* stepping on through the throes and delay - "confirms the place he has
  chosen" reads as final, and the arrows going away is what tells him it took.
- **A press after his delay has run brings him back on the next tick**: the delay is already served.
- **One press edge for the redeploy key.** The key's press edge moved from `Intent` to `Returns`, read by
  `CasualtySystem` and the choice alike, because the choice outlives the body that held the intent.
- **The stick's threshold**, `sim.commander.returnStep` 0.5: the press edge is the lean crossing it.
- **Ties west to east** fall to the order taken.
- **A confirmed spawn area stays locked** when a point is taken afterwards: he chose it while it was offered.
- **The prompt goes back over him** while his return point is out of view and he still has a body; gone, with the
  place out of view, there is none - the view goes there unless a friend at his machine stands, and then his panel
  carries it.
- **The panel shows the place whenever he is choosing**, under his status, `< START >`, `< POINT 2 >` (the second point
  taken) or `< HOLD >` (one that holds afterwards), on every machine - not only when the view is elsewhere. *Turned
  down:* showing it only when this machine's camera is elsewhere - the bar is the same for every player on every machine,
  and a panel that changed with another machine's camera would say different things on each.
- **The arrows are drawn over the trees**, as the down mark is: foliage hides what is beneath it (G0072), never the
  controls he is choosing with. Size and gap: `graphic.returnArrows.*`.

**DO NOT BUILD** - rejected, and likely to be re-proposed.

**No:** *A return point chosen by the camera or the mouse.* The choice is state on every machine (pillar 7); the camera
is one machine's.

**No:** *Mainframes, relics or a friend's side as candidates.* Ground the side holds, and only the points it took.

**No:** *Moving the muster, a crate's men or a recall to the return point.* One commander's choice is his alone; the
reserve's men still come at the rally point.

**No:** *A view that leaves the fight for one player's choice while another at his machine is standing.* Pillar 4.

**Revisit when** it has been played with two at one screen, and when a level runs so long that a man may sit out a fight
by never pressing.
