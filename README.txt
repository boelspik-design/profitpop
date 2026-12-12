ProfitPop - Fabric client mod (Minecraft 1.21.11)

BUILD
1. Install JDK 21.
2. Add the Gradle wrapper (easiest: generate a template at https://fabricmc.net/develop,
   copy its gradlew, gradlew.bat and gradle/ folder into this folder).
3. Run: ./gradlew build
4. Your mod is build/libs/profitpop-1.0.0.jar -> put it in .minecraft/mods with Fabric Loader + Fabric API.

SETUP IN-GAME
- /profit test   preview the animation
- /profit debug  prints every chat message to logs/latest.log
  Buy and sell an item on DonutSMP, find the real messages in the log, then edit the
  BUY / SELL patterns in ProfitTracker.java to match.
- /profit reset  forget tracked purchases
