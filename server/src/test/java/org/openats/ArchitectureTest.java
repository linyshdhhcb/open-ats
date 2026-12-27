package org.openats;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.*;

class ArchitectureTest {
    private static final String PREFIX = "org.openats.modules.";
    private static final Set<String> RETIRED_PACKAGES = Set.of("domain", "manager", "form", "enumeration");
    private static final Map<String, String> LAYERS = Map.of(
            "Mapper", "mapper", "Controller", "controller", "Service", "service",
            "Entity", "entity", "DTO", "dto", "VO", "vo", "Enum", "enums", "Constants", "constant");
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("org.openats");

    @Test
    void modulesAreAcyclic() {
        slices().matching(PREFIX + "(*)..").should().beFreeOfCycles().check(CLASSES);
    }

    @Test
    void onlySecurityInfrastructureAccessesTheSpringIdentityContext() {
        noClasses().that().resideOutsideOfPackage("org.openats.infrastructure.security..")
                .should().dependOnClassesThat().areAssignableTo(SecurityContextHolder.class)
                .check(CLASSES);
    }

    @Test
    void onlyPublicContractsCrossModuleBoundaries() {
        for (var type : CLASSES) {
            var origin = type.getPackageName();
            for (var edge : type.getDirectDependenciesFromSelf()) {
                String target = edge.getTargetClass().getPackageName();
                if (origin.startsWith("org.openats.common.")) {
                    assertFalse(target.startsWith("org.openats.infrastructure."), edge::getDescription);
                }
                if (!target.startsWith(PREFIX)) continue;
                String domain = target.substring(PREFIX.length()).split("\\.")[0];
                String owner = PREFIX + domain;
                boolean sameDomain = origin.equals(owner) || origin.startsWith(owner + ".");
                boolean contract = target.equals(owner + ".api") || target.startsWith(owner + ".api.");
                assertTrue(origin.startsWith(PREFIX) && (sameDomain || contract), edge::getDescription);
                if (origin.equals(owner + ".api") || origin.startsWith(owner + ".api.")) {
                    assertTrue(contract, edge::getDescription);
                }
            }
        }
    }

    @Test
    void mapperNamespacesAndTypesBelongToTheirDomain() throws Exception {
        var namespace = Pattern.compile("<mapper\\s+namespace=\"([^\"]+)\"");
        var statement = Pattern.compile("<(?:select|insert|update|delete)\\s+id=\"([^\"]+)\"");
        var domainReference = Pattern.compile("org\\.openats\\.modules\\.(\\w+)\\.");
        var xmlRoot = Path.of("src/main/resources/mapper");
        try (var paths = Files.walk(xmlRoot)) {
            var files = paths.filter(p -> p.toString().endsWith(".xml")).toList();
            assertFalse(files.isEmpty());
            for (var file : files) {
                String xml = Files.readString(file);
                var match = namespace.matcher(xml);
                assertTrue(match.find(), file.toString());
                var mapper = Class.forName(match.group(1));
                assertTrue(mapper.isInterface());
                // XML omits the Java root and the final mapper package, but keeps the feature path.
                Path relative = xmlRoot.relativize(file.getParent());
                String domain = relative.getName(0).toString();
                String feature = relative.toString().replace('\\', '.').replace('/', '.');
                boolean business = mapper.getName().startsWith(PREFIX);
                String root = business ? PREFIX : "org.openats.infrastructure.";
                assertEquals(root + feature + ".mapper", mapper.getPackageName(), file.toString());
                assertEquals(mapper.getSimpleName() + ".xml", file.getFileName().toString());
                var statements = statement.matcher(xml);
                while (statements.find()) {
                    var id = statements.group(1);
                    assertTrue(Arrays.stream(mapper.getMethods()).anyMatch(method -> method.getName().equals(id)),
                            file + " has no corresponding method for " + id);
                }
                var ref = domainReference.matcher(xml);
                while (ref.find()) {
                    assertTrue(business, file.toString());
                    assertEquals(domain, ref.group(1), file.toString());
                }
            }
        }
    }

    @Test
    void moduleSourcePathsMatchPackagesAndResponsibilities() throws Exception {
        var root = Path.of("src/main/java");
        try (var paths = Files.walk(root.resolve("org/openats/modules"))) {
            for (var file : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                String name = file.getFileName().toString();
                if (name.equals("package-info.java")) continue;
                String pkg = root.relativize(file.getParent()).toString().replace('\\', '.').replace('/', '.');
                assertTrue(pkg.matches("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)+"), pkg);
                assertTrue(Files.readString(file).contains("package " + pkg + ";"), file.toString());
                assertTrue(name.matches("[A-Z][A-Za-z0-9]*\\.java"), name);
                assertFalse(name.startsWith("Smart") || name.matches(".*(Dao|Manager|Form)\\.java"), name);
                String[] parts = pkg.substring(PREFIX.length()).split("\\.");
                for (String part : parts) assertFalse(RETIRED_PACKAGES.contains(part), pkg);
                String layer = parts[parts.length - 1];
                for (var entry : LAYERS.entrySet()) {
                    if (name.endsWith(entry.getKey() + ".java")) {
                        if (entry.getKey().equals("DTO") && parts.length == 2 && layer.equals("api")) continue;
                        assertEquals(entry.getValue(), layer, file.toString());
                    }
                }
            }
        }
    }

    @Test
    void noStaleSourceReferencesOrAllowlist() throws Exception {
        assertFalse(Files.exists(Path.of("src/test/resources/legacy-imports.txt")));
        try (var files = Files.walk(Path.of("src/main"))) {
            for (var file : files.filter(p -> p.toString().matches(".*\\.(java|xml|yaml)")).toList()) {
                String content = Files.readString(file);
                assertFalse(content.contains("net.lab1024.sa."), file.toString());
                assertFalse(content.contains("smart-") || content.contains("smartReload"), file.toString());
            }
        }
    }
}
