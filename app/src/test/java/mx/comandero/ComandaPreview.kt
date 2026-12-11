package mx.comandero

import mx.comandero.data.*
import java.io.File

/** Genera una comanda de ejemplo en ESC/POS y la guarda en args[0]. */
fun main(args: Array<String>) {
    val c = Cuenta(0, "PD000001", "00000995", "MESA 7", "", null, "14:19", 4, 3, 0.0, "", "", "", "Junto a la ventana", false)
    val l = listOf(
        Comanda.Linea(2.0, "TACOS DE ARRACHERA", "sin cebolla, salsa aparte"),
        Comanda.Linea(1.0, "HAMBURGUESA DOBLE CON TOCINO Y QUESO MANCHEGO GRATINADO", "término medio, papas sin sal y con extra de chipotle del lado"),
        Comanda.Linea(3.0, "AGUA DE JAMAICA", ""),
        Comanda.Linea(1.5, "CAMARÓN AL AJILLO (KG)", "ÑOÑO"),
    )
    File(args[0]).writeBytes(Comanda.generar(c, "ADMINISTRADOR", l, 48))
    File(args[1]).writeBytes(Comanda.generar(c, "ADMINISTRADOR", l, 32))
}
