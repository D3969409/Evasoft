package com.example.data

data class ChecklistItemDef(
    val id: String,
    val text: String,
    val detail: String? = null,
    val subGroup: String? = null
)

data class ChecklistSectionDef(
    val timeBadge: String,
    val title: String,
    val subtitle: String? = null,
    val items: List<ChecklistItemDef>
)

data class ChecklistTemplateDef(
    val type: ShiftChecklistType,
    val title: String,
    val subtitle: String,
    val schedule: String,
    val responsibleFieldLabel: String,
    val sections: List<ChecklistSectionDef>,
    val policyTitle: String? = null,
    val policyText: String? = null,
    val notesLabel: String,
    val signLeftLabel: String,
    val signRightLabel: String
) {
    val allItems: List<ChecklistItemDef> = sections.flatMap { it.items }
    val totalCount: Int = allItems.size
}

object ChecklistTemplates {

    val apertura = ChecklistTemplateDef(
        type = ShiftChecklistType.APERTURA,
        title = "Check List de Apertura",
        subtitle = "Operación, logística por tiempos y montaje de cocina",
        schedule = "Turno: 8:00 am – 4:50 pm",
        responsibleFieldLabel = "Cocinero apertura",
        sections = listOf(
            ChecklistSectionDef(
                timeBadge = "8:00 AM",
                title = "APERTURA DEL LOCAL",
                items = listOf(
                    ChecklistItemDef("ap_01", "Apertura del local."),
                    ChecklistItemDef("ap_02", "Verifico que tengan batería los celulares y tabletas, o los pongo a cargar."),
                    ChecklistItemDef("ap_03", "Barrido y trapeado del piso del local.")
                )
            ),
            ChecklistSectionDef(
                timeBadge = "8:15 AM",
                title = "EXCEDENTES Y CONTROL DE MERMAS",
                items = listOf(
                    ChecklistItemDef(
                        "ap_04",
                        "Verifico en los refris y congeladores existentes en cocina de producción y cocina general los excedentes de la línea de montaje de un día anterior para usarlos y evitar mermas.",
                        detail = "El material en mal estado se merma previa foto al grupo y pesado."
                    )
                )
            ),
            ChecklistSectionDef(
                timeBadge = "8:30 AM",
                title = "MONTAJE DE VERDURAS, FRUTAS Y ADEREZOS",
                subtitle = "Vital Box, Kitchen Box, Pasta Mía y Box Burguer",
                items = listOf(
                    // Verduras, frutas y complementos (20)
                    ChecklistItemDef("ap_05", "Rayado de 2 zanahorias.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_06", "Picado en cubos de 2 pepinos sin semilla.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_07", "Rayado de ½ betabel.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_08", "100 g de granos de elote amarillo en un bowl pequeño.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_09", "Mix de lechuga lavado en recipiente grande (romana, italiana, sangría, escarola y rodicio; entrega producción).", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_10", "Brócoli y calabaza italiana hervidos (por separado, al dente, no batidos).", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_11", "1 zanahoria hervida en rodajas.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_12", "1 tomate picado en cubos.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_13", "2 tomates en rodajas delgadas.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_14", "2 aguacates a la mano para las ensaladas.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_15", "Bastones de apio y zanahoria en agua (entrega producción).", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_16", "Tomates cherrys a la mano.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_17", "2 nopales en tiras, a la plancha y reservados en un bowl.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_18", "Cebolla caramelizada (entrega producción).", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_19", "12 uvas reservadas en un cambro.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_20", "Manzana verde entera reservada en un cambro.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_21", "5 champiñones fileteados.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_22", "Espinaca deshojada (20 g).", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_23", "Piña en rodajas en almíbar.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    ChecklistItemDef("ap_24", "Granola con frutos secos revuelta.", subGroup = "VERDURAS, FRUTAS Y COMPLEMENTOS"),
                    // Aderezos y miel (4)
                    ChecklistItemDef("ap_25", "15 vasos de Ranch.", subGroup = "ADEREZOS Y MIEL (VASOS 00 CON TAPA)"),
                    ChecklistItemDef("ap_26", "15 vasos de aderezo mostaza miel.", subGroup = "ADEREZOS Y MIEL (VASOS 00 CON TAPA)"),
                    ChecklistItemDef("ap_27", "5 aderezos mil islas.", subGroup = "ADEREZOS Y MIEL (VASOS 00 CON TAPA)"),
                    ChecklistItemDef("ap_28", "5 vasos de miel.", subGroup = "ADEREZOS Y MIEL (VASOS 00 CON TAPA)")
                )
            ),
            ChecklistSectionDef(
                timeBadge = "8:50 AM",
                title = "MONTAJE DE PROTEÍNAS (ESPACIO DE BARRA / ÁREA DE PLANCHA)",
                items = listOf(
                    ChecklistItemDef(
                        "ap_29",
                        "Elaboración y pre-freído de 12 boneless para Vital Box.",
                        detail = "Si no se usan, se pasan a las 12:30 pm al área de Wings Box."
                    ),
                    ChecklistItemDef(
                        "ap_30",
                        "Cocción de 10 órdenes de fajitas de pollo (1.3 kg) para pasta o Vital.",
                        detail = "Se mantienen hidratadas en un cambro; al salir en un pedido se sellan en la plancha de nuevo; se sazonan con Knorr Suiza."
                    ),
                    ChecklistItemDef(
                        "ap_31",
                        "Cocción de 5 órdenes de fajitas de arrachera (650 g) para pasta o Vital.",
                        detail = "Se mantienen hidratadas en un cambro; al salir en un pedido se sellan en la plancha de nuevo; se sazonan con Knorr Suiza."
                    ),
                    ChecklistItemDef("ap_32", "Cocido de 15 rebanadas de jamón."),
                    ChecklistItemDef("ap_33", "Cocinado de 15 rebanadas de tocino."),
                    ChecklistItemDef(
                        "ap_34",
                        "Cocción de 10 piezas de carne al 80%.",
                        detail = "Para cuando salgan en pedido se cocinen el 20% restante."
                    ),
                    ChecklistItemDef("ap_35", "En el congelador, tener a la mano 2 órdenes de camarones congeladas."),
                    ChecklistItemDef("ap_36", "Tengo salsa boloñesa; en caso de no tener suficiente, pedir más a producción."),
                    ChecklistItemDef(
                        "ap_37",
                        "Tengo 5 órdenes de papa a la francesa en el congelador listas para freír.",
                        detail = "Para no sacar papas aguadas o tiesas."
                    )
                )
            ),
            ChecklistSectionDef(
                timeBadge = "9:15 – 9:30 AM",
                title = "EQUIPOS, APLICACIONES E INICIO DE OPERACIÓN",
                items = listOf(
                    ChecklistItemDef("ap_38", "9:15 am: Tengo mi aceite (freidora de la estufa) y la plancha precalentada a llama mínima."),
                    ChecklistItemDef("ap_39", "9:20 am: Verifico que las apps estén listas para su funcionamiento y todo activado; si algo se desactiva por falta de inventario, informar al grupo para que se mande a comprar."),
                    ChecklistItemDef("ap_40", "9:30 am: Inicia la operación de Vital Box y Box Burguer.")
                )
            ),
            ChecklistSectionDef(
                timeBadge = "9:31 AM",
                title = "SOLICITUD DE INSUMOS A PRODUCCIÓN",
                items = listOf(
                    ChecklistItemDef("ap_41", "Me lleve a la cocina principal 5 porciones de cada pasta para tenerlas listas por si llegan a ocuparse (se mantienen en el congelador)."),
                    ChecklistItemDef("ap_42", "Me lleve las salsas a usar en Pasta Mía: pomodoro y pesto.", detail = "La Alfredo se hace al momento."),
                    ChecklistItemDef("ap_43", "Cebolla caramelizada."),
                    ChecklistItemDef("ap_44", "Me pase 3 aguas de cada sabor al congelador de cocina principal.")
                )
            ),
            ChecklistSectionDef(
                timeBadge = "9:40 AM",
                title = "RECEPCIÓN DE PROVEEDORES",
                items = listOf(
                    ChecklistItemDef("ap_45", "Producción recibe proveedores (a esta hora o cuando lleguen, según operación de cada proveedor) y realiza el pago.")
                )
            ),
            ChecklistSectionDef(
                timeBadge = "9:40 AM – 4:00 PM",
                title = "ATENCIÓN DE PEDIDOS",
                items = listOf(
                    ChecklistItemDef("ap_46", "9:40 a 11:59 am: Atiendo los pedidos de Vital Box, Pasta Mía y Kitchen Box."),
                    ChecklistItemDef("ap_47", "12:00 a 16:00 pm: Cocinero de apertura atiende Box Burguer, Kitchen Box y Pasta Mía; cocinero intermedio atiende Wings Box y Vital Box (se apoyan mutuamente según operación)."),
                    ChecklistItemDef("ap_48", "El proceso de atender pedidos es elaborarlos, empacarlos, cobrar y entregar de acuerdo con el procedimiento establecido.")
                )
            ),
            ChecklistSectionDef(
                timeBadge = "12:00 – 12:15 PM",
                title = "LLEGADA DE INTERMEDIO Y PRODUCCIÓN DEL DÍA",
                items = listOf(
                    ChecklistItemDef("ap_49", "12:00 pm: Al llegar el intermedio, prepara el montaje de Wings Box (salsas, bastones y papas a la mano — no las fríe), calienta su aceite de freidora y filtra aceite."),
                    ChecklistItemDef("ap_50", "12:10 pm: Tener a la mano en el congelador dedos de queso porcionados, aros de cebolla, papa criscut y papa gajo en un cambro donde no se estropeen con el peso."),
                    ChecklistItemDef(
                        "ap_51",
                        "12:15 pm: Empieza a elaborar producción mínima para el día: 4 kg de boneless pre-fritos y 2 kg de alitas y llena vasitos de Ranch.",
                        detail = "Para empacar se ponen en el micro 1.5 minutos para que salgan calientes. Esta producción es la mínima; puede variar por día y no exime elaborar más según la operación del día."
                    )
                )
            ),
            ChecklistSectionDef(
                timeBadge = "4:00 – 4:50 PM",
                title = "LIMPIEZA, ENTREGA DE TURNO Y SALIDA",
                items = listOf(
                    ChecklistItemDef("ap_52", "4:00 pm: El cocinero de apertura deja de cocinar y limpia su plancha para entregarla al turno entrante (5 min)."),
                    ChecklistItemDef("ap_53", "4:00 pm: El cocinero de intermedio (Erick) rellena línea de montaje de Vital."),
                    ChecklistItemDef("ap_54", "4:00 pm: El cocinero de intermedio (Jorge) se encarga del área de Wings: filtrar el aceite y limpiar esa área."),
                    ChecklistItemDef("ap_55", "4:05 pm: El cocinero de entrada lava trastes de su turno, barre y trapea el piso y saca la basura."),
                    ChecklistItemDef("ap_56", "4:45 pm: Entrega check list y cocina a sub jefa de cocina o jefa de cocina."),
                    ChecklistItemDef("ap_57", "4:50 pm: El cocinero puede retirarse si todo está listo y cuenta con autorización de la jefa de cocina.")
                )
            )
        ),
        policyTitle = "INSTRUCCIÓN PRINCIPAL — COMPRA DE INSUMOS",
        policyText = "En caso de requerir algún insumo durante el turno, mandar mensaje al grupo indicando qué se comprará y, previa autorización por ese medio, mandar a comprarlo o irlo a comprar (Waldos, Oxxo, 11 poniente).",
        notesLabel = "Observaciones / mermas / faltantes reportados al grupo",
        signLeftLabel = "ENTREGÓ — COCINERO DE APERTURA",
        signRightLabel = "REVISÓ Y AUTORIZÓ — SUB JEFA / JEFA DE COCINA"
    )

    val intermedio = ChecklistTemplateDef(
        type = ShiftChecklistType.INTERMEDIO,
        title = "Check List de Turno Intermedio",
        subtitle = "Organización de estaciones, operación y entrega de turno",
        schedule = "Turno: 4:00 pm – 9:30 pm",
        responsibleFieldLabel = "Cocinero intermedio",
        sections = listOf(
            ChecklistSectionDef(
                timeBadge = "4:00 PM",
                title = "MONTAJE DE LÍNEA DE SUSHI",
                items = listOf(
                    ChecklistItemDef(
                        "int_01",
                        "El cocinero de fría (Alfonso) monta su línea de sushi.",
                        detail = "La tienda operará de 4:00 pm a 00:00 hrs."
                    )
                )
            ),
            ChecklistSectionDef(
                timeBadge = "4:20 PM",
                title = "RECEPCIÓN DE LÍNEA DEL TURNO DE LA MAÑANA",
                items = listOf(
                    ChecklistItemDef(
                        "int_02",
                        "El cocinero de fría, con ayuda de Erick o Jorge (el que tenga menos actividad), recibe del turno de la mañana la sección de Pasta y Vital."
                    )
                )
            ),
            ChecklistSectionDef(
                timeBadge = "4:30 PM",
                title = "DISTRIBUCIÓN PRIMARIA DE ESTACIONES",
                items = listOf(
                    ChecklistItemDef(
                        "int_03",
                        "Auxiliar de cocina (Jorge) o quien cubra su función — 4:30 – 9:30 pm",
                        detail = "Se coloca en la sección de Wings Box y ayuda a Vital Box."
                    ),
                    ChecklistItemDef(
                        "int_04",
                        "Erick o quien cubra su función — 4:30 – 21:30 hrs.",
                        detail = "Lleva Vital Box y ayuda en mariscos."
                    ),
                    ChecklistItemDef(
                        "int_05",
                        "Cierre de fría o quien haga sus funciones — Hasta 21:30 hrs.",
                        detail = "Atiende sushi y mariscos; apoya a pastas si la operación lo requiere."
                    ),
                    ChecklistItemDef(
                        "int_06",
                        "Compañero de plancha (Griselda) o quien realice sus funciones — Hasta el cierre",
                        detail = "Atiende Box Burguer, Kitchen Box y Pasta Mía."
                    )
                )
            ),
            ChecklistSectionDef(
                timeBadge = "4:30 – 9:30 PM",
                title = "OPERACIÓN Y RELEVO AL CIERRE",
                items = listOf(
                    ChecklistItemDef("int_07", "Las áreas se mantienen en el orden establecido anteriormente durante todo el bloque."),
                    ChecklistItemDef("int_08", "A la salida del turno intermedio, las áreas se recorren: quien maneje el área fría absorbe sushi y Vital Box, sin detrimento de que quien esté en freído ayude en Vital o Pasta.")
                )
            ),
            ChecklistSectionDef(
                timeBadge = "21:20 HRS",
                title = "LIMPIEZA E INVENTARIO DE VERDURAS (COMPAÑERO QUE SE RETIRA)",
                items = listOf(
                    ChecklistItemDef("int_09", "Lava los trastes que estén sucios."),
                    ChecklistItemDef("int_10", "Barre y trapea el piso del área."),
                    ChecklistItemDef("int_11", "Saca la basura."),
                    ChecklistItemDef("int_12", "Contabiliza las verduras y las sube al WhatsApp del grupo para su mejor lectura y procesamiento.")
                )
            ),
            ChecklistSectionDef(
                timeBadge = "21:30 HRS",
                title = "ENTREGA Y SALIDA",
                items = listOf(
                    ChecklistItemDef("int_13", "Entrega de turno y salida del compañero de intermedio únicamente después de que la jefa o sub jefa de cocina le reciba su trabajo completo.")
                )
            )
        ),
        policyTitle = "PRINCIPIO OPERATIVO — APOYO EN EQUIPO",
        policyText = "Todos deben apoyar a todos. Esta distribución es únicamente una organización primaria de los puestos de trabajo y no exime de ayudar al compañero que más lo necesite según el ritmo de la operación.",
        notesLabel = "Observaciones / conteo de verduras enviado al grupo / incidencias",
        signLeftLabel = "ENTREGÓ — COCINERO INTERMEDIO",
        signRightLabel = "REVISÓ — SUB JEFA / JEFA DE COCINA"
    )

    val cierre = ChecklistTemplateDef(
        type = ShiftChecklistType.CIERRE,
        title = "Check List de Cierre",
        subtitle = "Apagado de equipos, limpieza profunda y cierre de turno",
        schedule = "Turno de cierre",
        responsibleFieldLabel = "Responsable de cierre",
        sections = listOf(
            ChecklistSectionDef(
                timeBadge = "CIERRE",
                title = "EQUIPOS, LIMPIEZA Y RESGUARDO",
                items = listOf(
                    ChecklistItemDef("cie_01", "Apagar gas, freidoras, plancha y salamandra."),
                    ChecklistItemDef("cie_02", "Limpieza profunda de equipos, campana y mesas."),
                    ChecklistItemDef("cie_03", "Guardar y etiquetar insumos con fecha PEPS."),
                    ChecklistItemDef("cie_04", "Barrer, tallar y sanitizar pisos y drenajes."),
                    ChecklistItemDef("cie_05", "Cerrar plataformas y registrar preliminar de caja."),
                    ChecklistItemDef("cie_06", "Asegurar accesos, cortinas y resguardo de equipos.")
                )
            )
        ),
        notesLabel = "Observaciones / mermas / incidencias de cierre",
        signLeftLabel = "ENTREGÓ — TURNO DE CIERRE",
        signRightLabel = "REVISÓ — SUB JEFA / JEFA DE COCINA"
    )

    fun templateFor(type: ShiftChecklistType): ChecklistTemplateDef = when (type) {
        ShiftChecklistType.APERTURA -> apertura
        ShiftChecklistType.INTERMEDIO -> intermedio
        ShiftChecklistType.CIERRE -> cierre
    }
}
