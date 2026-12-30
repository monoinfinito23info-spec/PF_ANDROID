package com.monoinfinito.precofacil.licensegenerator

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.security.GeneralSecurityException
import java.time.Instant
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    try {
        runGenerator(args)
    } catch (error: IllegalArgumentException) {
        System.err.println("Erro: ${error.message ?: "Argumentos ou chave inválidos."}")
        exitProcess(2)
    } catch (error: IllegalStateException) {
        System.err.println("Erro: ${error.message ?: "Não foi possível gerar a ativação."}")
        exitProcess(2)
    } catch (_: GeneralSecurityException) {
        System.err.println("Erro: não foi possível carregar ou usar a chave de assinatura.")
        exitProcess(2)
    } catch (_: java.io.IOException) {
        System.err.println("Erro: não foi possível ler o ficheiro de chave ou registar a emissão.")
        exitProcess(2)
    }
}

private fun runGenerator(args: Array<String>) {
    if (args.contains("--help")) {
        println(
            "Usage: --request-code PF1-XXXX-XXXX-XXXX-XXXX " +
                "[--customer NAME] [--note REF]"
        )
        return
    }
    val options = parseOptions(args)
    val requestCode = options["--request-code"]
        ?: throw IllegalArgumentException("--request-code is required.")
    val masterSecret = readMasterSecret()
    val generated = LicenseGenerator.generate(requestCode, masterSecret)
    val customer = options["--customer"].orEmpty()
    val note = options["--note"].orEmpty()

    if (customer.isNotBlank() || note.isNotBlank()) {
        appendCompanyRecord(requestCode, customer, note)
    }
    println("requestCode=$requestCode")
    println("activationKey=${generated.activationKey}")
    println("parity=VALID")
    println("verificationPublicKeyBase64=${generated.verificationPublicKeyBase64}")
}

private fun readMasterSecret(): String {
    val environmentSecret = System.getenv("PF_LICENSE_MASTER_SECRET")?.takeIf(String::isNotBlank)
    val secretFileValue = System.getenv("PF_LICENSE_MASTER_SECRET_FILE")?.takeIf(String::isNotBlank)
    require(environmentSecret == null || secretFileValue == null) {
        "Set only one of PF_LICENSE_MASTER_SECRET or PF_LICENSE_MASTER_SECRET_FILE."
    }
    if (environmentSecret != null) return environmentSecret
    if (secretFileValue == null) {
        throw IllegalStateException(
            "Set PF_LICENSE_MASTER_SECRET or PF_LICENSE_MASTER_SECRET_FILE."
        )
    }

    val secretFile = Path.of(secretFileValue).toRealPath()
    val repoRoot = findRepositoryRoot(Path.of(System.getProperty("user.dir")))
    require(repoRoot == null || !secretFile.startsWith(repoRoot)) {
        "The private key file must be outside the repository."
    }
    return Files.readString(secretFile, StandardCharsets.UTF_8).trim()
        .ifEmpty { throw IllegalArgumentException("The private key file is empty.") }
}

private fun findRepositoryRoot(start: Path): Path? {
    var current = start.toAbsolutePath().normalize()
    while (true) {
        if (Files.exists(current.resolve(".git")) &&
            Files.exists(current.resolve("settings.gradle.kts"))
        ) {
            return current
        }
        current = current.parent ?: return null
    }
}

private fun parseOptions(args: Array<String>): Map<String, String> {
    val values = mutableMapOf<String, String>()
    var index = 0
    while (index < args.size) {
        val option = args[index]
        require(option in setOf("--request-code", "--customer", "--note")) {
            "Unknown option: $option"
        }
        require(index + 1 < args.size) { "Missing value for $option." }
        require(values.put(option, args[index + 1]) == null) {
            "Option $option may only be supplied once."
        }
        index += 2
    }
    return values
}

private fun appendCompanyRecord(requestCode: String, customer: String, note: String) {
    val path = Path.of("issued-licenses.csv")
    if (note.isNotBlank() && Files.exists(path)) {
        val existingPurchase = Files.readAllLines(path, StandardCharsets.UTF_8)
            .map(::parseCsvRow)
            .firstOrNull { row -> row.size == 4 && row[3] == note }
        if (existingPurchase != null) {
            require(existingPurchase[1] == requestCode) {
                "This purchase reference already has an activation for a different device."
            }
            return
        }
    }
    val row = listOf(Instant.now().toString(), requestCode, customer, note)
        .joinToString(separator = ",", postfix = "\n", transform = ::csvField)
    Files.writeString(
        path,
        row,
        StandardCharsets.UTF_8,
        StandardOpenOption.CREATE,
        StandardOpenOption.APPEND
    )
}

private fun csvField(value: String): String =
    "\"" + value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\""

private fun parseCsvRow(line: String): List<String> {
    val fields = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var index = 0
    while (index < line.length) {
        val character = line[index]
        when {
            quoted && character == '"' && index + 1 < line.length && line[index + 1] == '"' -> {
                field.append('"')
                index++
            }
            character == '"' -> quoted = !quoted
            character == ',' && !quoted -> {
                fields += field.toString()
                field.setLength(0)
            }
            else -> field.append(character)
        }
        index++
    }
    if (quoted) return emptyList()
    fields += field.toString()
    return fields
}
