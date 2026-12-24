package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccessLevel(val rank: Int, val label: String) {
    COCINA(1, "Cocina"),
    JEFATURA(2, "Jefatura de Cocina"),
    GERENCIA(3, "Gerencia"),
    DIRECCION(4, "Dirección General");

    fun canAccess(required: AccessLevel): Boolean = this.rank >= required.rank
}

enum class JobPosition(
    val label: String,
    val level: AccessLevel,
    val firestoreRole: AccessRole
) {
    DIRECCION("Dirección General", AccessLevel.DIRECCION, AccessRole.SUPER_ADMIN),
    GERENTE_OPERACIONES("Gerente de Operaciones", AccessLevel.GERENCIA, AccessRole.ADMIN),
    GERENTE_ADMINISTRATIVO("Gerente Administrativo", AccessLevel.GERENCIA, AccessRole.ADMIN),
    JEFE_COCINA("Jefe de Cocina", AccessLevel.JEFATURA, AccessRole.SUPERVISOR),
    SUB_JEFE_COCINA("Sub Jefe de Cocina", AccessLevel.JEFATURA, AccessRole.SUPERVISOR),
    COCINERO("Cocinero", AccessLevel.COCINA, AccessRole.OPERADOR),
    AUX_COCINA("Aux. de Cocina", AccessLevel.COCINA, AccessRole.OPERADOR);

    companion object {
        fun fromRaw(raw: String?): JobPosition =
            entries.firstOrNull { it.name == raw } ?: COCINERO

        fun fromRole(role: AccessRole): JobPosition = when (role) {
            AccessRole.SUPER_ADMIN -> DIRECCION
            AccessRole.ADMIN -> GERENTE_OPERACIONES
            AccessRole.SUPERVISOR -> JEFE_COCINA
            AccessRole.OPERADOR -> COCINERO
        }
    }
}

enum class AppModule(val label: String, val minLevel: AccessLevel) {
    DIRECCION_INFORMES("Informes Dirección", AccessLevel.DIRECCION),
    GERENCIA_ESTADISTICAS("Ventas y Costos", AccessLevel.GERENCIA),
    PERSONAL_NOMINA("Pre-nómina y Créditos", AccessLevel.GERENCIA),
    SUPERVISION("Visitas de Supervisión", AccessLevel.GERENCIA),
    CORTE_VALORES("Corte del Día", AccessLevel.JEFATURA),
    ASISTENCIAS("Asistencias", AccessLevel.JEFATURA),
    METAS_UNIDAD("Metas de Unidad", AccessLevel.JEFATURA),
    CORTE_PRELIMINAR("Preliminar de Caja", AccessLevel.COCINA),
    CHECKLISTS("Checklists", AccessLevel.COCINA),
    TAREAS("Tareas y Traspasos", AccessLevel.COCINA),
    PEDIDO_CEDIS("Pedido a CEDIS", AccessLevel.COCINA),
    APRENDIZAJE("Recetarios y NOM-251", AccessLevel.COCINA),
    APROBACIONES("Aprobaciones", AccessLevel.GERENCIA),
    EQUIPO("Personal y Accesos", AccessLevel.DIRECCION),
    NUBE("Nube y Reportes", AccessLevel.GERENCIA);
}

enum class SalesChannel(val label: String, val isDigitalApp: Boolean, val isCash: Boolean) {
    UBER("Uber", true, false),
    DIDI_VOUCHER("DiDi Food", true, false),
    RAPPI("Rappi", true, false),
    DIDI_EFECTIVO("DiDi Efectivo", true, true),
    VENTA_FISICA("Venta Física", false, true)
}

@Keep
@IgnoreExtraProperties
data class BusinessUnit(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val weeklySalesGoal: Double = 0.0,
    val prodCostTargetPct: Double = 44.0,
    val appTaxPct: Double = 11.0,
    val indirectCostPct: Double = 3.2,
    val rentPct: Double = 6.0,
    val staffFoodPct: Double = 1.8,
    val payrollPct: Double = 15.0,
    val minAppRating: Double = 4.6,
    val maxWeeklyComplaints: Int = 15,
    val hasAppChannels: Boolean = true,
    val stores: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CedisCatalogItem(
    val supplier: String,
    val name: String,
    val estimatedUnitCost: Double = 0.0
)

object DefaultOrgCatalog {
    const val ALL_UNITS_ID = "TODAS"

    val defaultAllStores = listOf(
        "Box Burguer",
        "Vital Box",
        "Wings Box",
        "Kitchen Box",
        "Nori Box",
        "Maki Rimba",
        "Pasta Mía",
        "Sal & Sur",
        "Sea Food Box"
    )

    val expenseSuppliers = listOf(
        "Sam's Club",
        "Bodega Aurrera",
        "Frutica",
        "Costa Mía",
        "City Club",
        "Toyo Foods",
        "Pablin",
        "Carnemart",
        "Frailesca",
        "Waldo's",
        "Oxxo",
        "Otros"
    )

    val defaultIndustrialEquipment = listOf(
        "Plancha",
        "Freidora",
        "Salamandra",
        "Mesas de trabajo",
        "Congeladores",
        "Refrigeradores",
        "Equipo menor de cocina",
        "Equipo de cómputo",
        "Equipos celulares"
    )

    val defaultLocalAndQualityChecks = listOf(
        "Limpieza de pisos",
        "Limpieza de paredes",
        "Limpieza de fachada",
        "Montaje de alimentos",
        "Tiempos de producción",
        "Sistema PEPS",
        "Gestión de inventario",
        "Limpieza de personal",
        "Atención a clientes"
    )

    val defaultUnits = listOf(
        BusinessUnit(
            id = "dk_box",
            name = "Dark Kitchen Box",
            shortName = "DK Box",
            weeklySalesGoal = 119000.0,
            prodCostTargetPct = 44.0,
            appTaxPct = 11.0,
            indirectCostPct = 3.2,
            rentPct = 6.0,
            staffFoodPct = 1.8,
            payrollPct = 15.0,
            minAppRating = 4.6,
            maxWeeklyComplaints = 15,
            hasAppChannels = true,
            stores = listOf("Box Burguer", "Vital Box", "Wings Box", "Kitchen Box", "Nori Box", "Maki Rimba", "Pasta Mía", "Sal & Sur", "Sea Food Box")
        ),
        BusinessUnit(
            id = "dk_furia",
            name = "Dark Kitchen Furia",
            shortName = "DK Furia",
            weeklySalesGoal = 85000.0,
            prodCostTargetPct = 44.0,
            appTaxPct = 11.0,
            indirectCostPct = 3.2,
            rentPct = 6.0,
            staffFoodPct = 1.8,
            payrollPct = 15.0,
            minAppRating = 4.6,
            maxWeeklyComplaints = 15,
            hasAppChannels = true,
            stores = listOf("Box Burguer", "Wings Box", "Vital Box", "Kitchen Box", "Nori Box", "Pasta Mía", "Sal & Sur")
        ),
        BusinessUnit(
            id = "distrito_25",
            name = "Distrito 25",
            shortName = "Distrito 25",
            weeklySalesGoal = 47000.0,
            prodCostTargetPct = 40.0,
            appTaxPct = 0.0,
            indirectCostPct = 3.2,
            rentPct = 6.0,
            staffFoodPct = 1.8,
            payrollPct = 18.0,
            minAppRating = 0.0,
            maxWeeklyComplaints = 5,
            hasAppChannels = false,
            stores = listOf("Distrito 25", "Sal & Sur", "Box Burguer")
        ),
        BusinessUnit(
            id = "suc_teran",
            name = "Sucursal Terán",
            shortName = "Terán",
            weeklySalesGoal = 119000.0,
            prodCostTargetPct = 42.0,
            appTaxPct = 11.0,
            indirectCostPct = 3.2,
            rentPct = 6.0,
            staffFoodPct = 1.8,
            payrollPct = 15.0,
            minAppRating = 4.6,
            maxWeeklyComplaints = 15,
            hasAppChannels = true,
            stores = listOf("Box Burguer", "Vital Box", "Wings Box", "Kitchen Box", "Nori Box", "Pasta Mía", "Sal & Sur")
        )
    )

    // Complete official CEDIS supplier catalog extracted from Formato_de_Pedido_a_CEDIS_-_Mercadito_de_Sabores.pdf (13 suppliers)
    val cedisCatalogBySupplier: Map<String, List<String>> = linkedMapOf(
        "SAMS" to listOf(
            "Chapata", "Parrillero", "Queso americano", "Crutones",
            "Aderezo mil islas", "Aderezo mostaza miel", "Salchicha de res",
            "Pan Wonder Hot Dog", "Papa criscut", "Puré de papa instantáneo", "Ajo picado"
        ),
        "BODEGA" to listOf(
            "Finas hierbas", "Aceite cocina económico", "Tortillina burrera", "Media crema",
            "Frijoles refritos", "Arroz extra", "Producto lácteo", "Fusilli", "Penne", "Spaguetti",
            "Panela", "Jabón", "Cloro", "Coca cola 600", "Pepsi 600", "Manzanita 600",
            "Mirinda 600", "Mirinda 400", "Manzanita 400", "Queso amarillo derretido",
            "Elote amarillo", "Brócoli congelado", "Oroweat", "Huevo", "Té negro sobre",
            "Té Lipton", "Leche", "Surimi", "Pasita", "Arándano", "Jamón caro", "Granola",
            "Harina trigo", "Horchata flor Tabasco", "Azúcar", "Tostitos", "Atún", "Chipotle",
            "Papel de baño", "Trapos cocina", "Sal", "Tostitos verdes individual"
        ),
        "CITY CLUB" to listOf("Alga nori", "Queso crema", "Costal harina trigo"),
        "TOYO" to listOf(
            "Arroz sushi costal", "Alga nori paquete", "Naruto pieza", "Udon pieza",
            "Miso", "Edamame", "Vinagre arroz", "Hondashi", "Soya galón", "Panko costal"
        ),
        "FRUTICA" to listOf(
            "Lechuga italiana", "Lechuga sangría", "Lechuga romana", "Zanahoria leña",
            "Pepino", "Tomate", "Cebolla", "Calabaza italiana", "Uva verde", "Manzana verde",
            "Tomate cherry", "Aguacate", "Champiñones", "Apio", "Betabel", "Espinaca",
            "Chile serrano", "Tomate verde", "Epazote", "Chile jalapeño", "Zanahoria", "Papa",
            "Chayote", "Cilantro", "Cebollín", "Mango", "Fresa", "Limón", "Piña"
        ),
        "MERCADITO DE ESPECIAS" to listOf(
            "Limón pimienta", "Knor suiza", "Ajo polvo", "Cebolla polvo", "Pimienta polvo", "Coco rayado"
        ),
        "CARNEMART" to listOf(
            "Pan brioche", "Pan súper bimbollo", "Aros de cebolla", "Dedos de queso",
            "Mayonesa bolsa", "Catsup sobre", "Queso blanco rebanado", "BBQ galón",
            "Ranch galón", "Mango habanero galón", "Bufallo galón", "Carne hamburguesa sirloin",
            "Chiles en vinagre 2 kg", "Queso parmesano galón", "Pepinillos"
        ),
        "DISTRITO POLLO" to listOf("Pechuga", "Alitas", "Corte americano", "Boneless"),
        "FRAILESCA" to listOf(
            "Papas a la francesa", "Papa gajo", "Arrachera natural", "Carne molida de res",
            "Chuleta", "Margarina", "Chorizo chiapaneco", "Carne de puerco bistec", "Tocino", "Jamón"
        ),
        "PABLIN" to listOf(
            "7x7 liso", "Hamburguesero", "Contenedor 17x14", "Contenedor 14x15",
            "Bolsa blanca mediana", "Bolsa No 20", "Tenedor", "Cuchara",
            "Vaso 00 con tapa", "Vaso 16 L", "PET 500 ml", "Aluminio 100 mts",
            "Bolsa basura", "Papel alimenticio cuadros", "Vaso helado chico con tapa",
            "Vaso 1/2 litro unicel con tapa", "Vaso 1 litro unicel con tapa", "Popotes",
            "Palillos", "Vitalfilm"
        ),
        "COSTA MÍA" to listOf(
            "Camarón sushi", "Camarón pasta", "Ostión", "Calamar", "Caracol", "Atún lomo", "Salmón medallón"
        ),
        "OTROS" to listOf("Mole oaxaqueño", "Etiquetas mercadito", "Piña lata"),
        "MR WINGS" to listOf(
            "Salsa limón pimienta", "Salsa teriyaki", "Salsa naranja chipotle",
            "Salsa pila Hot", "Salsa extrema", "Salsa crema habanero", "Salsa mezcal"
        )
    )

    fun unitName(unitId: String): String = when (unitId) {
        ALL_UNITS_ID -> "Todas las unidades"
        else -> defaultUnits.firstOrNull { it.id == unitId }?.name ?: unitId
    }

    fun shortUnitName(unitId: String): String = when (unitId) {
        ALL_UNITS_ID -> "Grupo"
        else -> defaultUnits.firstOrNull { it.id == unitId }?.shortName ?: unitId
    }
}
