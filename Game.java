package ru.alphabet;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class Game {
    private record Tile(String letter, String name, Block block) {}
    private record Member(ServerPlayer player, Vec3 home, GameType mode) {}
    private enum Phase { COUNTDOWN, SPIN, RUN, DROP }

    private static final List<Tile> TILES = List.of(
            new Tile("А", "Алмазный блок", Blocks.DIAMOND_BLOCK),
            new Tile("Б", "Булыжник", Blocks.COBBLESTONE),
            new Tile("В", "Верстак", Blocks.CRAFTING_TABLE),
            new Tile("Г", "Глина", Blocks.CLAY),
            new Tile("Д", "Дубовые доски", Blocks.OAK_PLANKS),
            new Tile("Ж", "Железный блок", Blocks.IRON_BLOCK),
            new Tile("З", "Золотой блок", Blocks.GOLD_BLOCK),
            new Tile("И", "Изумрудный блок", Blocks.EMERALD_BLOCK),
            new Tile("К", "Кирпичи", Blocks.BRICKS),
            new Tile("Л", "Лазуритовый блок", Blocks.LAPIS_BLOCK),
            new Tile("М", "Медный блок", Blocks.WAXED_COPPER_BLOCK),
            new Tile("Н", "Незерак", Blocks.NETHERRACK),
            new Tile("О", "Обсидиан", Blocks.OBSIDIAN),
            new Tile("П", "Песчаник", Blocks.SANDSTONE),
            new Tile("Р", "Редстоуновый блок", Blocks.REDSTONE_BLOCK),
            new Tile("С", "Сноп сена", Blocks.HAY_BLOCK),
            new Tile("Т", "Тыква", Blocks.PUMPKIN),
            new Tile("У", "Угольный блок", Blocks.COAL_BLOCK),
            new Tile("Ш", "Шерсть", Blocks.WHITE_WOOL),
            new Tile("Э", "Эндерняк", Blocks.END_STONE));

    private static final int COLS = 5, SIZE = 3;

    private static final List<Member> members = new ArrayList<>();
    private static final List<Member> alive = new ArrayList<>();
    private static ServerLevel level;
    private static BlockPos origin;
    private static Phase phase;
    private static StartPayload settings;
    private static int ticks, round, target;

    public static void start(ServerPlayer starter, StartPayload payload) {
        if (level != null) { starter.sendSystemMessage(Component.literal("Игра уже идёт")); return; }
        ServerLevel world = (ServerLevel) starter.level();
        BlockPos corner = starter.blockPosition().offset(-7, 30, -6);
        int rows = TILES.size() / COLS;
        if (corner.getY() + 4 > world.getMaxY()
                || !BlockPos.betweenClosedStream(corner, corner.offset(COLS * SIZE - 1, 3, rows * SIZE - 1))
                        .allMatch(world::isEmptyBlock)) {
            starter.sendSystemMessage(Component.literal("Над вами нет свободного места, выйдите на открытое место"));
            return;
        }
        level = world;
        origin = corner;
        settings = new StartPayload(Math.clamp(payload.rounds(), 1, 100),
                Math.clamp(payload.seconds(), 3, 15), payload.hint());
        build(-1);
        for (ServerPlayer p : world.players()) {
            Member m = new Member(p, p.position(), p.gameMode.getGameModeForPlayer());
            members.add(m);
            alive.add(m);
            p.setGameMode(GameType.ADVENTURE);
            toArena(p);
        }
        round = 0;
        next(Phase.COUNTDOWN, 200);
    }

    public static void tick() {
        if (level == null) return;
        for (Member m : new ArrayList<>(alive)) {
            if (m.player.getY() < origin.getY() - 5 || m.player.level() != level) {
                alive.remove(m);
                m.player.setGameMode(GameType.SPECTATOR);
                toArena(m.player);
                say("§c" + m.player.getName().getString() + " выбывает!");
            }
        }
        if (alive.isEmpty()) { say("§eВсе выбыли. Игра окончена на раунде " + round); stop(); return; }

        ticks--;
        if (phase == Phase.COUNTDOWN && ticks > 0 && ticks % 20 == 0) say("§eСтарт через " + ticks / 20);
        if (phase == Phase.SPIN && ticks > 0 && ticks % 4 == 0)
            bar("§b§l" + TILES.get(level.getRandom().nextInt(TILES.size())).letter);
        if (phase == Phase.RUN && ticks > 0 && ticks % 20 == 0)
            bar("§eБуква §l" + TILES.get(target).letter + "§r§e: " + ticks / 20);
        if (ticks > 0) return;

        switch (phase) {
            case COUNTDOWN -> nextRound();
            case SPIN -> {
                target = level.getRandom().nextInt(TILES.size());
                Tile t = TILES.get(target);
                say("§aВыпала буква §l" + t.letter + (settings.hint() ? "§r§a (" + t.name + ")" : ""));
                next(Phase.RUN, settings.seconds() * 20);
            }
            case RUN -> { build(target); next(Phase.DROP, 100); }
            case DROP -> {
                build(-1);
                if (round >= settings.rounds()) {
                    for (Member m : alive) say("§6Победитель: " + m.player.getName().getString());
                    stop();
                } else nextRound();
            }
        }
    }

    private static void nextRound() {
        round++;
        say("§7Раунд " + round + " из " + settings.rounds());
        next(Phase.SPIN, 40);
    }

    private static void next(Phase p, int duration) { phase = p; ticks = duration; }

    /** only == -1: вся площадка, иначе остаётся одна плитка. */
    private static void build(int only) {
        for (int i = 0; i < TILES.size(); i++) {
            Block block = only == -1 || only == i ? TILES.get(i).block : Blocks.AIR;
            for (int x = 0; x < SIZE; x++)
                for (int z = 0; z < SIZE; z++)
                    level.setBlock(tilePos(i).offset(x, 0, z), block.defaultBlockState(), 2);
        }
    }

    private static BlockPos tilePos(int i) { return origin.offset(i % COLS * SIZE, 0, i / COLS * SIZE); }

    private static void toArena(ServerPlayer p) {
        p.teleportTo(origin.getX() + 7.5, origin.getY() + 1, origin.getZ() + 6.5);
        p.resetFallDistance();
    }

    private static void restore(Member m) {
        m.player.teleportTo(level, m.home.x, m.home.y, m.home.z,
                java.util.Set.of(), m.player.getYRot(), m.player.getXRot(), true);
        m.player.setGameMode(m.mode);
        m.player.resetFallDistance();
    }

    public static void leave(ServerPlayer p) {
        for (Member m : new ArrayList<>(members)) {
            if (m.player == p) { restore(m); members.remove(m); alive.remove(m); }
        }
    }

    public static void stop() {
        if (level == null) return;
        members.forEach(Game::restore);
        for (int i = 0; i < TILES.size(); i++)
            for (int x = 0; x < SIZE; x++)
                for (int z = 0; z < SIZE; z++)
                    level.setBlock(tilePos(i).offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
        members.clear();
        alive.clear();
        level = null;
    }

    private static void say(String s) {
        members.forEach(m -> m.player.sendSystemMessage(Component.literal(s)));
    }

    private static void bar(String s) {
        members.forEach(m -> m.player.displayClientMessage(Component.literal(s), true));
    }
}
