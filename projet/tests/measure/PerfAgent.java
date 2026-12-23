import java.lang.instrument.Instrumentation;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Loaded into a running server by perf.py: "<file to write> <types|blocks|info|gc|bench>". */
public final class PerfAgent {
    private static final int CALLS = 4_000_000;
    private static final int ROUNDS = 9;
    private static final String GATE = "oas.mobs_blocker.SpawnGate";
    static MethodHandle spawnHandle;
    static MethodHandle entryHandle;
    static long sink;

    private static final class Calls {
        static final MethodHandle SPAWN = spawnHandle;
        static final MethodHandle ENTRY = entryHandle;
    }

    public static void agentmain(String text, Instrumentation instrumentation) throws Exception {
        String[] words = text.split(" ");
        String answer;
        try {
            answer = switch (words[1]) {
                case "types" -> types(instrumentation);
                case "bench" -> bench(instrumentation);
                case "blocks" -> blocks(instrumentation);
                case "gc" -> gc();
                default -> info();
            };
        } catch (Throwable e) {
            java.io.StringWriter trace = new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(trace));
            answer = "ERROR " + trace;
        }
        Files.writeString(Path.of(words[0]), answer);
    }

    private static Class<?> find(Instrumentation instrumentation, String name) throws Exception {
        for (Class<?> type : instrumentation.getAllLoadedClasses()) {
            if (name.equals(GATE) && type.getName().equals("oas.mobs_blocker.neoforge.MobsBlockerNeoForge")) {
                type = Class.forName(GATE, true, type.getClassLoader());
            }
            if (type.getName().equals(name) && type.getClassLoader() != null) {
                Module own = PerfAgent.class.getModule();
                if (type.getModule().isNamed()) {
                    instrumentation.redefineModule(type.getModule(), Set.of(), Map.of(),
                        Map.of(type.getPackageName(), Set.of(own)), Set.of(), Map.of());
                }
                return type;
            }
        }
        throw new ClassNotFoundException(name);
    }

    private static List<Object> entityTypes(Instrumentation instrumentation) throws Exception {
        Class<?> type = find(instrumentation, "net.minecraft.world.entity.EntityType");
        List<Object> found = new ArrayList<>();
        for (Field field : type.getFields()) {
            if (field.getType() == type) {
                found.add(field.get(null));
            }
        }
        return found;
    }

    private static String types(Instrumentation instrumentation) throws Exception {
        Method id = find(instrumentation, "net.minecraft.world.entity.EntityType").getMethod("getKey",
            find(instrumentation, "net.minecraft.world.entity.EntityType"));
        List<String> ids = new ArrayList<>();
        for (Object type : entityTypes(instrumentation)) {
            ids.add(id.invoke(null, type).toString());
        }
        return String.join("\n", ids);
    }

    private static String blocks(Instrumentation instrumentation) throws Exception {
        Class<?> entityType = find(instrumentation, "net.minecraft.world.entity.EntityType");
        Object command = find(instrumentation, "net.minecraft.world.entity.MobSpawnType").getField("COMMAND").get(null);
        return find(instrumentation, GATE).getMethod("refusesSpawn", entityType, Enum.class)
            .invoke(null, entityType.getField("ALLAY").get(null), command).toString();
    }

    private static String bench(Instrumentation instrumentation) throws Throwable {
        Class<?> entityType = find(instrumentation, "net.minecraft.world.entity.EntityType");
        Class<?> entity = find(instrumentation, "net.minecraft.world.entity.Entity");
        Class<?> level = find(instrumentation, "net.minecraft.world.level.Level");
        Object[] reasons = find(instrumentation, "net.minecraft.world.entity.MobSpawnType").getEnumConstants();
        if (spawnHandle == null) {
            Class<?> gate = find(instrumentation, GATE);
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            spawnHandle = lookup.unreflect(gate.getMethod("refusesSpawn", entityType, Enum.class))
                .asType(java.lang.invoke.MethodType.methodType(boolean.class, Object.class, Object.class));
            entryHandle = lookup.unreflect(gate.getMethod("refusesEntry", entity, boolean.class))
                .asType(java.lang.invoke.MethodType.methodType(boolean.class, Object.class, boolean.class));
        }
        Object server = find(instrumentation, "net.neoforged.neoforge.server.ServerLifecycleHooks").getMethod("getCurrentServer").invoke(null);
        find(instrumentation, "net.minecraft.server.MinecraftServer");
        Object world = server.getClass().getMethod("overworld").invoke(server);
        Method create = entityType.getMethod("create", level);
        List<Object> types = new ArrayList<>();
        List<Object> mobs = new ArrayList<>();
        for (String name : new String[] {"ZOMBIE", "PIG", "SKELETON", "COW", "CREEPER", "SHEEP", "SPIDER", "BAT"}) {
            Object type = entityType.getField(name).get(null);
            types.add(type);
            mobs.add(create.invoke(type, world));
        }
        Object[] typeArray = types.toArray();
        Object[] mobArray = mobs.toArray();
        double[] spawn = new double[ROUNDS];
        double[] entry = new double[ROUNDS];
        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        for (int round = 0; round < ROUNDS; round++) {
            long begin = threads.getCurrentThreadCpuTime();
            sink += spawnLoop(typeArray, reasons);
            long middle = threads.getCurrentThreadCpuTime();
            sink += entryLoop(mobArray);
            spawn[round] = (middle - begin) / (double) CALLS;
            entry[round] = (threads.getCurrentThreadCpuTime() - middle) / (double) CALLS;
        }
        return median(spawn) + " " + median(entry);
    }

    private static long spawnLoop(Object[] types, Object[] reasons) throws Throwable {
        long refused = 0;
        for (int i = 0; i < CALLS; i++) {
            if ((boolean) Calls.SPAWN.invokeExact(types[i & 7], reasons[i % reasons.length])) {
                refused++;
            }
        }
        return refused;
    }

    private static long entryLoop(Object[] mobs) throws Throwable {
        long refused = 0;
        for (int i = 0; i < CALLS; i++) {
            if ((boolean) Calls.ENTRY.invokeExact(mobs[i & 7], false)) {
                refused++;
            }
        }
        return refused;
    }

    private static double median(double[] rounds) {
        double[] warm = Arrays.copyOfRange(rounds, 4, rounds.length);
        Arrays.sort(warm);
        return warm[warm.length / 2];
    }

    private static String gc() throws Exception {
        for (int i = 0; i < 3; i++) {
            System.gc();
            Thread.sleep(300);
        }
        var memory = ManagementFactory.getMemoryMXBean();
        return memory.getHeapMemoryUsage().getUsed() + " " + memory.getNonHeapMemoryUsage().getUsed();
    }

    private static String info() {
        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        long cpu = -1;
        for (ThreadInfo thread : threads.getThreadInfo(threads.getAllThreadIds())) {
            if (thread != null && thread.getThreadName().equals("Server thread")) {
                cpu = threads.getThreadCpuTime(thread.getThreadId());
            }
        }
        return ManagementFactory.getRuntimeMXBean().getStartTime() + " " + cpu;
    }
}
