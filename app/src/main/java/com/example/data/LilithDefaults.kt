package com.example.data

object LilithDefaults {
    val defaultTiles: List<TileEntity> = listOf(
        TileEntity("chat", "CHAT", "ONLINE", "chat", "chat", "#00FF66", 0),
        TileEntity("voice", "VOICE", "DUPLEX", "voice", "mic", "#00F0FF", 1),
        TileEntity("models", "MODELS", "READY", "models", "memory", "#B026FF", 2),
        TileEntity("cloud_api", "CLOUD API", "FREE-TIER", "cloud_api", "cloud", "#38BDF8", 3),
        TileEntity("orb_skin", "ORB SKIN", "ORB", "orb_skin", "blur", "#FF3B5C", 4),
        TileEntity("ide", "IDE", "IDE", "ide", "code", "#00FF66", 5),
        TileEntity("sandbox", "SANDBOX", "PR00T", "sandbox", "terminal", "#FFB020", 6),
        TileEntity("browser", "BROWSER", "ADBLOCK", "browser", "public", "#00F0FF", 7),
        TileEntity("knowledge", "KNOWLEDGE", "SCALE", "knowledge", "psychology", "#B026FF", 8),
        TileEntity("skills", "SKILLS", "READY", "skills", "auto_awesome", "#00FF66", 9),
        TileEntity("re_lab", "RE LAB", "REA", "re_lab", "bug_report", "#FF3B5C", 10),
        TileEntity("asm_lab", "ASM LAB", "0x7F", "asm_lab", "developer_board", "#FFB020", 11),
        TileEntity("maths_lab", "MATHS LAB", "SOLVER", "maths_lab", "functions", "#38BDF8", 12),
        TileEntity("black_box", "BLACK BOX", "GUARD", "black_box", "shield", "#FF3B5C", 13),
        TileEntity("blueprint", "BLUEPRINT", "RUN", "blueprint", "schema", "#00F0FF", 14),
        TileEntity("scratch", "SCRATCH", "S-CH", "scratch", "layers", "#FFB020", 15),
        TileEntity("rag_mem", "RAG MEM", "INDEXED", "rag_mem", "hub", "#B026FF", 16),
        TileEntity("plugins", "PLUGINS", "LOADED", "plugins", "extension", "#00FF66", 17),
        TileEntity("bot_studio", "BOT STUDIO", "SWARM", "bot_studio", "smart_toy", "#38BDF8", 18),
        TileEntity("vault", "VAULT", "TEE", "vault", "lock", "#FF3B5C", 19),
        TileEntity("settings", "SETTINGS", "SYS", "settings", "settings", "#00F0FF", 20)
    )

    val defaultBlueprintTasks: List<BlueprintTaskEntity> = listOf(
        BlueprintTaskEntity(
            code = "SPEC-01",
            title = "Single Heavy Fiber Governance",
            phase = "CORE",
            status = "ACTIVE",
            detail = "Enforce max_heavy_fibers=1 with deterministic LIFO resource teardown."
        ),
        BlueprintTaskEntity(
            code = "SPEC-02",
            title = "O_DIRECT + io_uring PLE Bypass",
            phase = "SPEED",
            status = "READY",
            detail = "Shard 2 PLE N-gram lookups bypass page cache via 16 MB aligned buffer."
        ),
        BlueprintTaskEntity(
            code = "SPEC-03",
            title = "Blind Hardware Keystore Vault",
            phase = "SECURITY",
            status = "ACTIVE",
            detail = "Encrypt API keys at rest; zero transient byte arrays after HTTP teardown."
        ),
        BlueprintTaskEntity(
            code = "T-01",
            title = "Rolling 16-Slot Black Box Ring",
            phase = "RECOVERY",
            status = "ACTIVE",
            detail = "Automatic crash capture to Universal Gotcha log and one-tap rollback."
        ),
        BlueprintTaskEntity(
            code = "T-02",
            title = "Duplex Voice & Whisper AGC",
            phase = "VOICE",
            status = "READY",
            detail = "Prosody tag parser with low-dB whisper-back cadence adaptation."
        )
    )

    val defaultSkills: List<SkillEntity> = listOf(
        SkillEntity(
            id = "ecc",
            name = "affaan-m/ECC",
            repo = "affaan-m/ECC",
            description = "Structured engineering checklist, context discipline, and multi-file diff workflow.",
            markdownBody = "# SKILL: ECC\n- Enforce clean zero-fluff modular architecture.\n- Verify builds before declaring completion.\n- Log regressions into universal gotchas.",
            enabled = true
        ),
        SkillEntity(
            id = "rea_fork",
            name = "arrBisto/rea-fork",
            repo = "arrBisto/rea-fork",
            description = "Static ELF/APK binary inspection, section slicing, and ARM64 control-flow notes.",
            markdownBody = "# SKILL: REA-FORK\n- Parse ELF64 headers first (magic, e_machine, e_entry).\n- Map dynamic symbols and GOT/PLT references.\n- Document findings concisely.",
            enabled = true
        ),
        SkillEntity(
            id = "craft_anything",
            name = "arrBisto/craft-anything",
            repo = "arrBisto/craft-anything",
            description = "Rapid prototyping blueprint for hardware, UI, and systems tools with tight constraints.",
            markdownBody = "# SKILL: CRAFT-ANYTHING\n- Decompose deliverables into atomic testable units.\n- Favor zero-allocation hot paths and clear interfaces.",
            enabled = false
        ),
        SkillEntity(
            id = "cli_anything",
            name = "HKUDS/CLI-Anything",
            repo = "HKUDS/CLI-Anything",
            description = "Dynamic CLI wrapper conventions for sandboxed PRoot and local shell toolchains.",
            markdownBody = "# SKILL: CLI-ANYTHING\n- Wrap shell invocations with explicit timeouts.\n- Return structured exit code + stdout/stderr summaries.",
            enabled = false
        )
    )
}
