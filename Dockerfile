# Ambiente local de testes espelhando a producao da Tribu Ki
# PaperMC 26.4.1 | Java 25 | RAM limitada a 1536M (como no Xiaomi 13)
FROM itzg/minecraft-server:java25

ENV EULA="TRUE" \
    TYPE="PAPER" \
    VERSION="26.4.1" \
    MEMORY="1536M" \
    DIFFICULTY="normal" \
    MODE="survival" \
    MOTD="Tribu Ki - Ambiente Local (Paper 26.4.1)" \
    ENABLE_RCON="TRUE" \
    REMOVE_OLD_MODS="TRUE" \
    SYNC_SKIP_NEWER_IN_DESTINATION="FALSE"

# 25565: Minecraft Java | 5005: Debug remoto JDWP (opcional)
EXPOSE 25565 5005
