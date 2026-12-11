package mx.comandero.data

import mx.comandero.dbf.DOS850
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Genera el ticket de comanda en ESC/POS para impresoras térmicas de 80 mm (48 columnas)
 * o de 58 mm (32 columnas). Usa la página de códigos PC850, igual que los DBF de MRTienda,
 * así los acentos y la Ñ salen bien.
 */
object Comanda {

    data class Linea(val cantidad: Double, val texto: String, val comentario: String)

    fun desdePendientes(items: List<NuevaPartida>) = items.map {
        Linea(it.cantidad, it.producto.cantar.ifBlank { it.producto.nombre }, it.comentario)
    }

    fun desdePartidas(items: List<Partida>) = items.map { Linea(it.cantidad, it.descripcion, it.comentario) }

    fun generar(
        cuenta: Cuenta,
        mesero: String,
        lineas: List<Linea>,
        columnas: Int = 48,
        titulo: String = "COMANDA",
        cortar: Boolean = true,
        ahora: LocalDateTime = LocalDateTime.now(),
    ): ByteArray {
        val out = ByteArrayOutputStream()
        fun cmd(vararg b: Int) = b.forEach { out.write(it) }
        fun txt(s: String) = out.write(s.toByteArray(DOS850))
        fun ln(s: String = "") = txt(s + "\n")

        cmd(0x1B, 0x40)                 // ESC @  inicializar
        cmd(0x1B, 0x74, 2)              // ESC t 2  página de códigos PC850
        cmd(0x1B, 0x61, 1)              // centrado
        cmd(0x1D, 0x21, 0x11)           // doble alto y ancho
        ln(titulo)
        ln(if (cuenta.mesa.uppercase().startsWith("MESA")) cuenta.mesa else "MESA ${cuenta.mesa}")
        cmd(0x1D, 0x21, 0x00)
        ln("Folio ${cuenta.folio}  ·  ${cuenta.comensales} pers.".replace("·", "-"))
        ln(ahora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "  " + mesero)
        cmd(0x1B, 0x61, 0)              // izquierda
        ln("-".repeat(columnas))

        // Productos en negritas y doble alto (más legibles en cocina; el ancho no cambia).
        for (l in lineas) {
            val cant = if (l.cantidad % 1.0 == 0.0) l.cantidad.toLong().toString() else l.cantidad.toString()
            cmd(0x1B, 0x45, 1)          // negritas
            cmd(0x1D, 0x21, 0x01)       // doble alto
            envolver("$cant  ${l.texto}", columnas, sangria = cant.length + 2).forEach { ln(it) }
            cmd(0x1D, 0x21, 0x00)
            cmd(0x1B, 0x45, 0)
            if (l.comentario.isNotBlank())
                envolver(">> ${l.comentario}", columnas - 3, sangria = 3).forEach { ln("   $it") }
        }
        ln("-".repeat(columnas))
        if (cuenta.observaciones.isNotBlank()) envolver("Obs: ${cuenta.observaciones}", columnas, 5).forEach { ln(it) }
        ln(); ln(); ln()
        if (cortar) cmd(0x1D, 0x56, 0x42, 0x00) // GS V B 0: avanzar y corte parcial
        return out.toByteArray()
    }

    /** Parte un texto en renglones de [ancho] columnas; los renglones siguientes llevan [sangria]. */
    fun envolver(texto: String, ancho: Int, sangria: Int = 0): List<String> {
        val res = mutableListOf<String>()
        var resto = texto.trim()
        var primera = true
        while (resto.isNotEmpty()) {
            val pref = if (primera) "" else " ".repeat(sangria)
            val disp = ancho - pref.length
            if (resto.length <= disp) { res += pref + resto; break }
            var corte = resto.lastIndexOf(' ', disp)
            if (corte <= 0) corte = disp
            res += pref + resto.substring(0, corte).trimEnd()
            resto = resto.substring(corte).trimStart()
            primera = false
        }
        return res
    }
}
