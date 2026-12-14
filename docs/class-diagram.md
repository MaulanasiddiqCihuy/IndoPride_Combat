# Diagram Kelas IndoPride Combat

Diagram dibagi per bagian supaya mudah dibaca dan dijelaskan. Hanya anggota penting yang ditampilkan.

## 1. Objek Permainan

```mermaid
classDiagram
    direction TB
    class GameObject {
        <<abstract>>
        +double x
        +double y
        +double vx
        +isActive() boolean
        +bounds() Rectangle2D
    }
    class Fighter {
        +double hp
        +double energy
        +update(Controls, Fighter, List) void
        +takeHit(double, int, double, int) boolean
    }
    class Projectile {
        <<abstract>>
        +boolean alive
        +update(Fighter) void
        +draw(Graphics2D, long) void
    }
    GameObject <|-- Fighter
    GameObject <|-- Projectile
    Projectile <|-- EnergyBall
    Projectile <|-- AntSwarm
    Projectile <|-- AngelLaser
    Projectile <|-- BoarCharge
    Projectile <|-- SkillFx
    Projectile <|-- HealFx
    Projectile <|-- LiquidBeam
    Projectile <|-- KdLaser
    Projectile <|-- ParTree
    Projectile <|-- MegBull
    Fighter --> CharacterData : data
    Fighter *-- SkillSet : skills
    Projectile --> Fighter : owner
```

Turunan `Projectile` lainnya: `FistCrack`, `FufAcid`, `FufChasers`, `FufHakim`, `GiantBurst`, `KdBarracks`, `KdUnderwear`, `MegIsland`, `MegTextLaser`, `MulCrowd`, `MulRoadRain`, `ParCar`, `ParWave`.

## 2. Skill Karakter (Strategy)

```mermaid
classDiagram
    class SkillSet {
        <<interface>>
        +cooldowns() int[]
        +duration(Fighter, int) int
        +skill1(Fighter, Fighter, List, int, int) void
        +skill2(Fighter, Fighter, List, int, int) void
        +skill3(Fighter, Fighter, List, int, int) void
    }
    SkillSet <|.. BasicSkills
    SkillSet <|.. GufronSkills
    SkillSet <|.. MulSkills
    SkillSet <|.. MegSkills
    SkillSet <|.. FufSkills
    SkillSet <|.. DrSkills
    SkillSet <|.. KdSkills
    SkillSet <|.. ParSkills
    SkillSets ..> SkillSet : memilih
    Fighter o-- SkillSet
```

## 3. Data, DAO, dan Controller

```mermaid
classDiagram
    class Dao~T~ {
        <<interface>>
        +insert(T) void
        +findById(int) T
        +findAll() List
        +delete(int) void
    }
    class UserDao {
        <<interface>>
    }
    class ScoreDao {
        <<interface>>
    }
    Dao <|-- UserDao
    Dao <|-- ScoreDao
    UserDao <|.. MySqlUserDao
    ScoreDao <|.. MySqlScoreDao
    DaoFactory ..> UserDao : membuat
    DaoFactory ..> ScoreDao : membuat
    MySqlUserDao ..> Database
    MySqlScoreDao ..> Database
    AuthController --> UserDao
    ProfileController --> UserDao
    ProfileController --> ScoreDao
    ScoreController --> ScoreDao
    ScoreController ..> ScoreExporter
    UserDao ..> User
    ScoreDao ..> Score
    User "1" <-- "0..*" Score : userId
```

## 4. Layar dan Game Loop

```mermaid
classDiagram
    class ScreenPanel {
        <<abstract>>
        #update() void
    }
    class Runnable {
        <<interface>>
    }
    class GameLoop {
        +start() void
        +stop() void
    }
    Runnable <|.. GameLoop
    ScreenPanel *-- GameLoop
    ScreenPanel <|-- LoginPanel
    ScreenPanel <|-- MainMenuPanel
    ScreenPanel <|-- CharacterSelectPanel
    ScreenPanel <|-- ScoreboardPanel
    ScreenPanel <|-- ProfilePanel
    ScreenPanel <|-- SurvivalIntroPanel
    ScreenPanel <|-- BattlePanel
    ScreenPanel <|-- SurvivalPanel
    BattlePanel o-- Fighter
    BattlePanel o-- Projectile
    SurvivalPanel o-- Fighter
    SurvivalPanel ..> SurvivalSave
```

Layar lain: `AdventureMapPanel`, `CharacterGalleryPanel`, `DifficultyPanel`, `LoadingPanel`, `MapSelectPanel`, `SettingsPanel`.

## 5. Eksepsi

```mermaid
classDiagram
    Exception <|-- GameException
    GameException <|-- AccountException
    GameException <|-- DatabaseException
    GameException <|-- ExportException
    GameException <|-- SaveException
```
