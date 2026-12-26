import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.net.*;
import javax.tools.ToolProvider;

public class LocalCheck {
    public static void main(String[] args) throws Exception {
        Path classes = Path.of("target/classes");
        Files.createDirectories(classes);
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("Un JDK est requis");
        int result = compiler.run(null, System.out, System.err,
                "-d", classes.toString(),
                "src/main/java/com/example/App.java");
        if (result != 0) throw new IllegalStateException("Compilation échouée");
        System.out.println("Compilation Java " + Runtime.version().feature() + " : OK");

        var buffer = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (var loader = new URLClassLoader(new URL[]{classes.toUri().toURL()})) {
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            try {
                Class.forName("com.example.App", true, loader)
                        .getMethod("main", String[].class)
                        .invoke(null, (Object) new String[0]);
            } finally {
                System.setOut(original);
            }
        }
        String output = buffer.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        System.out.print(output);
        if (!output.equals("Bonjour\nAu revoir\n")) throw new AssertionError("Sortie inattendue");
        System.out.println("Contrôle fonctionnel : 1 réussi, 0 échec (sans JUnit).");
    }
}
