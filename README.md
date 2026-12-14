# Color Filters (Minecraft 1.21.1 - Fabric)

NVIDIA Freestyle-inspired GPU post-processing color filters for Minecraft 1.21.1 (Fabric).

## Requisitos

- **Java Development Kit (JDK) 21** (`JAVA_HOME` apontando para JDK 21)
- **Minecraft 1.21.1**
- **Fabric Loader >= 0.16.0**
- **Fabric API (1.21.1)**
- **Mod Menu** (opcional, para acesso pela lista de mods)

## Como compilar o `.jar`

Na raiz do projeto, execute:

```bash
./gradlew build
```

No Windows (PowerShell ou CMD):

```bat
gradlew.bat build
```

O arquivo `.jar` compilado será gerado em:

```text
build/libs/color-filters-1.21.1-1.0.0.jar
```

## Atalhos padrão (Options -> Controls -> Color Filters)

- **F8**: Toggle Color Filters (ativa/desativa instantaneamente)
- **F9**: Open Color Filter Settings (abre o menu Kairo's Color Filters)
