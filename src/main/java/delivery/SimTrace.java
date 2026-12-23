package src.main.java.delivery;

import javax.tools.*;
import java.io.*;
import java.lang.reflect.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Часть симулятора: узнаёт, какие функции сработали внутри других функций.
 *
 * При запуске берёт исходный код проекта, в памяти добавляет в начало каждой функции
 * отметку «я сработала», собирает эту копию и запускает симулятор уже с ней.
 * Файлы на диске не меняются, номера строк остаются прежними.
 */
class SimTrace {
    /** Запустить симулятор на копии с отметками. false — не получилось, нужен обычный запуск. */
    static boolean run(Path root, String[] args) {
        Method start;
        try {
            Path folder = root.resolve("src").resolve("main").resolve("java").resolve("delivery");
            List<String> names = new ArrayList<>();
            for (Executable e : new SimCalls(new HashMap<>()).all()) names.add(SimCalls.id(e));
            Map<String, byte[]> classes = compile(marked(folder, names));
            if (classes == null) return false;
            ClassLoader loader = new Loader(classes);
            String here = SimTrace.class.getPackage().getName() + ".";
            Field f = loader.loadClass(here + "SimCalls").getDeclaredField("ids");
            f.setAccessible(true);
            f.set(null, names.toArray(new String[0]));
            start = loader.loadClass(here + "Simulator").getDeclaredMethod("start", Path.class, String[].class);
            start.setAccessible(true);
        } catch (Exception | LinkageError e) {
            return false;
        }
        try {
            start.invoke(null, root, args);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            return false;
        }
        return true;
    }

    /** Исходный код всех файлов; в функции из списка names вставлены отметки. */
    private static Map<String, String> marked(Path folder, List<String> names) throws IOException {
        Map<String, String> files = new TreeMap<>();
        try (DirectoryStream<Path> list = Files.newDirectoryStream(folder, "*.java")) {
            for (Path p : list) {
                files.put(p.getFileName().toString(), new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
            }
        }
        SimSource source = new SimSource(folder);
        Map<String, TreeMap<Integer, String>> places = new HashMap<>();
        for (int i = 0; i < names.size(); i++) {
            int at = source.find(names.get(i)).start;
            String file = names.get(i).substring(0, names.get(i).indexOf('.')) + ".java";
            if (at > 0) places.computeIfAbsent(file, k -> new TreeMap<>()).put(at, "SimCalls.hit[" + i + "]=true;");
        }
        for (String file : places.keySet()) {
            StringBuilder text = new StringBuilder(files.get(file));
            // с конца файла к началу, чтобы вставки не сдвигали друг друга
            for (Map.Entry<Integer, String> place : places.get(file).descendingMap().entrySet()) {
                text.insert(place.getKey(), place.getValue());
            }
            files.put(file, text.toString());
        }
        return files;
    }

    private static Map<String, byte[]> compile(Map<String, String> files) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) return null;
        Map<String, ByteArrayOutputStream> out = new HashMap<>();
        List<JavaFileObject> sources = new ArrayList<>();
        for (Map.Entry<String, String> f : files.entrySet()) {
            sources.add(new SimpleJavaFileObject(URI.create("string:///" + f.getKey()), JavaFileObject.Kind.SOURCE) {
                @Override
                public CharSequence getCharContent(boolean ignore) {
                    return f.getValue();
                }
            });
        }
        DiagnosticCollector<JavaFileObject> quiet = new DiagnosticCollector<>();
        try (JavaFileManager manager = new ForwardingJavaFileManager<JavaFileManager>(
                compiler.getStandardFileManager(quiet, null, StandardCharsets.UTF_8)) {
            @Override
            public JavaFileObject getJavaFileForOutput(Location place, String name, JavaFileObject.Kind kind, FileObject from) {
                return new SimpleJavaFileObject(URI.create("bytes:///" + name.replace('.', '/') + ".class"), kind) {
                    @Override
                    public OutputStream openOutputStream() {
                        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                        out.put(name, bytes);
                        return bytes;
                    }
                };
            }
        }) {
            boolean ok = compiler.getTask(new StringWriter(), manager, quiet, Arrays.asList("-g", "-proc:none", "-nowarn"), null, sources).call();
            if (!ok) return null;
        }
        Map<String, byte[]> classes = new HashMap<>();
        for (String name : out.keySet()) classes.put(name, out.get(name).toByteArray());
        return classes;
    }

    /** Загружает собранную копию вместо обычных классов проекта. */
    private static class Loader extends ClassLoader {
        private final Map<String, byte[]> classes;

        Loader(Map<String, byte[]> classes) {
            super(Loader.class.getClassLoader());
            this.classes = classes;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c != null) return c;
                byte[] code = classes.get(name);
                return code == null ? super.loadClass(name, resolve) : defineClass(name, code, 0, code.length);
            }
        }
    }
}
