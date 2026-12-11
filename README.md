<div align="center">

<h1>Chronicles of Steel</h1>

<!-- <img src="docs/images/logo.png" alt="Chronicles of Steel"/> -->

<img src="https://img.shields.io/badge/Version-1.0.0-8B5A2B?style=for-the-badge" alt="Version 1.0.0"/>
<img src="https://img.shields.io/badge/Minecraft-1.20.1%20%7C%201.21.1-62B47A?style=for-the-badge" alt="Minecraft 1.20.1 | 1.21.1"/>
<img src="https://img.shields.io/badge/Loaders-NeoForge%20%7C%20Forge-DF8A3A?style=for-the-badge" alt="NeoForge | Forge"/>
<a href="https://www.curseforge.com/minecraft/mc-mods/chaosapi"><img src="https://img.shields.io/badge/Requires-ChaosAPI-E07A5F?style=for-the-badge" alt="Requires ChaosAPI"/></a>
<br/>
<img src="https://img.shields.io/badge/Language-English-8B5A2B?style=for-the-badge" alt="English"/>
<a href="README.ru.md"><img src="https://img.shields.io/badge/Язык-Русский-C9B48F?style=for-the-badge" alt="Русский"/></a>

<p><i>Give every blade, pickaxe, shield, and armor piece a living biography in Minecraft. Track deeds across dimensions, awaken passive and cursed traits, preserve broken relics, and exhibit legendary gear in your Hall of Legends.</i></p>

<h2>Living History &amp; Awakened Steel</h2>

<h3>Every Weapon Remembers Its Maker</h3>
<p>Every tool, weapon, shield, and piece of armor remembers the smith who forged it, the realms it crossed, and the battles it survived. Press <strong>H</strong> on any held or hovered item to open its Chronicle — a personal ledger with combat, mining, and defense stats, a live Next Milestone progress bar, and up to twenty-five etched milestones.</p>

<!-- TODO: Insert screenshot of ChronicleScreen with Boss Trophy Frame, Next Milestone bar, and ChaosLib GUI blur -->

<h3>Awakened &amp; Cursed Traits</h3>
<p>Proven gear awakens passive Vanilla+ powers: blades gain radiant strength against the undead or draw extra experience from fallen foes, deep-mining tools grant haste and bonus ore drops, armor hardens against knockback and wear, and realm-spanning relics quicken your stride. Darker deeds leave their own mark — slaying peaceful mobs awakens Bloodlust for raw melee power at the cost of hunger, while repeated owner deaths bind an Undying Oath that shields dropped gear from fire, lava, and explosions.</p>

<h3>Selectable Titles &amp; Boss Trophy Frames</h3>
<p>Great feats unlock epithets like <em>Abyss Bane</em>, <em>Deep Devourer</em>, and <em>Blood Reaper</em> that you can equip directly in the Chronicle header. Defeating the Ender Dragon, Wither, Warden, or other bosses awards ornate trophy frames that transform the look of your item's Chronicle card and tooltip.</p>

<h2>Rituals, Broken Relics &amp; Hall of Legends</h2>

<h3>Broken Relics &amp; Soul Transfer</h3>
<p>Awakened or titled relics never vanish when their durability hits zero. Instead, they shatter into a <strong>Broken Relic</strong> at 1 durability — sealing their combat stats and passive traits while preserving every stat, title, and milestone until restored on an anvil, via Mending, or directly on a Pedestal. Upgrading from iron or diamond to netherite? Place your old relic on a Chronicler's Pedestal and use a Memory Shard to seal and transfer its soul onto your new weapon.</p>

<h3>Hall of Legends, Master's Mark &amp; Redemption</h3>
<p>Exhibit prized artifacts on rotating 3D Chronicler's Pedestals or display full loadouts on Armory Stands to inspect combined Legacy Scores and trigger the <strong>Forged Unity</strong> armor set bonus. Smiths who awaken five or more items earn the rank of Master Smith, allowing them to rename a Smithing Stamp on an anvil and permanently engrave their motto for cheaper repairs. Offer an Enchanted Golden Apple at the Pedestal for a Redemption Ritual to purge curses, export any relic's saga into a signed Written Book with a Chronicler's Tome, and check server standings via <code>/chronicles info</code> and <code>/chronicles top</code>.</p>

<!-- TODO: Insert screenshot of 3D Chronicler's Pedestals, Armory Stands, and ritual particles -->

<h2>GPU Visuals, Compatibility &amp; Building</h2>

<h3>Powered by ChaosAPI &amp; Ready for Modpacks</h3>
<p>Built on <strong>ChaosAPI (ChaosLib)</strong> for GPU-cached 3D pedestals and stands, emissive runic rings, server-synced ritual bursts, dynamic block lighting, custom break particles, frosted GUI blur, and Iris/Oculus-compatible shader auras. Includes optional soft support for <strong>Accessories</strong> (1.21.1) and <strong>Curios</strong> (1.20.1) so chronicled trinkets track kills and dimensions seamlessly.</p>

<!-- TODO: Insert screenshot of ArmoryScreen and Broken Relic / Shift-expanded tooltips -->

<h3>Building from Source</h3>
<p>Requires <strong>ChaosAPI (ChaosLib)</strong> 2.0.0+. Run <code>./gradlew build</code> from the repository root (JDK 21 for NeoForge 1.21.1 on <code>main</code>, JDK 17 for Forge 1.20.1 on <code>forge-1.20.1</code>); compiled mod jars are output to <code>build/libs</code>.</p>

<h2>Roadmap</h2>

<div align="left">

- [x] ChaosAPI (ChaosLib) GPU-animated pedestals, Armory Stands, shader auras, colored light, and GUI blur
- [x] Broken Relic state at 1 durability with anvil, Mending, and Pedestal restoration
- [x] Optional Accessories (1.21.1) and Curios (1.20.1) slot tracking and passive trait support
- [x] Live Next Milestone progress bar inside the Chronicle interface
- [ ] Resource-pack showcase models driven by awakened level and broken relic properties
- [ ] Lectern integration and server-wide Chronicle Archive synchronization
- [ ] Custom boss trophy frame presets via datapacks

</div>

<br/>

<a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-EF9421?style=for-the-badge" alt="MIT License"/></a>

<p><strong>Credits:</strong> Created by <strong>clo3eX</strong></p>

</div>
