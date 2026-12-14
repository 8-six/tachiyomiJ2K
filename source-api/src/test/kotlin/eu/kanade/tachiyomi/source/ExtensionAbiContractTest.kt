@file:Suppress("DEPRECATION") // The contract test reads deprecated ABI members on purpose.

package eu.kanade.tachiyomi.source

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.reflect.Constructor
import java.lang.reflect.Method

class ExtensionAbiContractTest {
    private data class Reference(
        val className: String,
        val member: String,
        val descriptor: String,
    )

    @Test
    fun `every host member referenced by real extensions exists with the exact JVM descriptor`() {
        val references = loadHostReferences()
        val failures = mutableListOf<String>()

        for (reference in references) {
            val failure = checkReference(reference)

            if (failure != null) {
                failures.add(failure)
            }
        }

        assertEquals(HOST_REFERENCE_COUNT, references.size)
        assertTrue(failures.isEmpty(), failures.joinToString(separator = "\n"))
    }

    @Test
    fun `interface defaults are JVM default methods with DefaultImpls bridges`() {
        val filterList = Source::class.java.getMethod("getFilterList")
        val language = CatalogueSource::class.java.getMethod("getLanguage")
        val sourceDefaults = Class.forName("eu.kanade.tachiyomi.source.Source\$DefaultImpls")
        val catalogueDefaults = Class.forName("eu.kanade.tachiyomi.source.CatalogueSource\$DefaultImpls")

        assertTrue(filterList.isDefault)
        assertTrue(language.isDefault)
        assertTrue(sourceDefaults.declaredMethods.any { it.name == "getFilterList" })
        assertTrue(catalogueDefaults.declaredMethods.any { it.name == "getLanguage" })
    }

    private fun loadHostReferences(): List<Reference> =
        REFERENCES
            .filter { reference -> reference.className.startsWith(HOST_PREFIX) }
            .filterNot { reference -> reference.className.startsWith(EXTENSION_PREFIX) }

    private fun checkReference(reference: Reference): String? {
        val type =
            try {
                Class.forName(reference.className.replace(oldValue = "/", newValue = "."))
            } catch (_: ClassNotFoundException) {
                return "Missing class ${reference.className}"
            }

        return when {
            reference.member == "<init>" -> checkConstructor(type, reference)
            reference.descriptor.startsWith("(") -> checkMethod(type, reference)
            else -> checkField(type, reference)
        }
    }

    private fun checkConstructor(
        type: Class<*>,
        reference: Reference,
    ): String? {
        val isFound =
            type.declaredConstructors.any { constructor -> constructorDescriptor(constructor) == reference.descriptor }

        return if (isFound) null else "Missing constructor ${type.name} ${reference.descriptor}"
    }

    private fun checkMethod(
        type: Class<*>,
        reference: Reference,
    ): String? {
        val isFound =
            findMethod(
                type = type,
                name = reference.member,
                descriptor = reference.descriptor,
                visited = mutableSetOf(),
            )

        return if (isFound) null else "Missing method ${type.name}.${reference.member}${reference.descriptor}"
    }

    private fun checkField(
        type: Class<*>,
        reference: Reference,
    ): String? {
        val isFound =
            findField(
                type = type,
                name = reference.member,
                descriptor = reference.descriptor,
                visited = mutableSetOf(),
            )

        return if (isFound) null else "Missing field ${type.name}.${reference.member}:${reference.descriptor}"
    }

    private fun findMethod(
        type: Class<*>,
        name: String,
        descriptor: String,
        visited: MutableSet<Class<*>>,
    ): Boolean {
        if (!visited.add(type)) return false

        val isDeclared =
            type.declaredMethods.any { method ->
                method.name == name && methodDescriptor(method) == descriptor
            }

        return isDeclared ||
            type.superclass?.let { superclass ->
                findMethod(type = superclass, name = name, descriptor = descriptor, visited = visited)
            } == true ||
            type.interfaces.any { iface ->
                findMethod(type = iface, name = name, descriptor = descriptor, visited = visited)
            }
    }

    private fun findField(
        type: Class<*>,
        name: String,
        descriptor: String,
        visited: MutableSet<Class<*>>,
    ): Boolean {
        if (!visited.add(type)) return false

        val isDeclared =
            type.declaredFields.any { field ->
                field.name == name && descriptor(field.type) == descriptor
            }

        return isDeclared ||
            type.superclass?.let { superclass ->
                findField(type = superclass, name = name, descriptor = descriptor, visited = visited)
            } == true ||
            type.interfaces.any { iface ->
                findField(type = iface, name = name, descriptor = descriptor, visited = visited)
            }
    }

    private fun methodDescriptor(method: Method): String =
        buildString {
            append('(')
            method.parameterTypes.forEach { type -> append(descriptor(type)) }
            append(')')
            append(descriptor(method.returnType))
        }

    private fun constructorDescriptor(constructor: Constructor<*>): String =
        buildString {
            append('(')
            constructor.parameterTypes.forEach { type -> append(descriptor(type)) }
            append(")V")
        }

    private fun descriptor(type: Class<*>): String =
        when {
            type == Void.TYPE -> "V"
            type == Boolean::class.java -> "Z"
            type == Byte::class.java -> "B"
            type == Char::class.java -> "C"
            type == Short::class.java -> "S"
            type == Int::class.java -> "I"
            type == Long::class.java -> "J"
            type == Float::class.java -> "F"
            type == Double::class.java -> "D"
            type.isArray -> "[" + descriptor(checkNotNull(type.componentType) { "Array type has no component" })
            else -> "L" + type.name.replace(oldValue = ".", newValue = "/") + ";"
        }

    private companion object {
        const val HOST_PREFIX = "eu/kanade/tachiyomi/"
        const val EXTENSION_PREFIX = "eu/kanade/tachiyomi/extension/"
        const val HOST_REFERENCE_COUNT = 106

        val REFERENCE_PATTERN = Regex("^L([^;]+);\\.([^:]+):(.+)$")

        val REFERENCES: List<Reference> by lazy {
            val stream = ExtensionAbiContractTest::class.java.getResourceAsStream("/ext-api-refs.txt")
            val lines =
                checkNotNull(stream) { "ext-api-refs.txt is missing from test resources" }.bufferedReader().useLines {
                    it.toList()
                }

            val parsed =
                lines
                    .asSequence()
                    .map(String::trim)
                    .filter(String::isNotEmpty)
                    .map { line ->
                        val match = REFERENCE_PATTERN.matchEntire(line)

                        checkNotNull(match) { "Unrecognized reference: $line" }
                        val (className, member, descriptor) = match.destructured

                        Reference(className, member, descriptor)
                    }

            parsed.toList()
        }
    }
}
