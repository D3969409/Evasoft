package com.example.data

object RecipesVitalAndBox {

    val vitalBox = BrandRecipeBook(
        brand = RecipeBrandId.VITAL_BOX,
        title = "Recetario Visual — Vital Box",
        subtitle = "Guía de armado, gramajes y desglose para los 28 platillos del menú Vital Box.",
        generalRules = listOf(
            "Aderezos y Papas: Todos los platillos llevan su aderezo indicado; las papas a la francesa salen sazonadas con limón pimienta y con 2 sobres de catsup.",
            "Proteína estándar: Los platillos sin gramaje específico llevan 130 g en crudo / 100 g en cocido.",
            "Poke Bowl: Base de arroz o pasta: 250 g; base de lechuga: hasta 2/3 del contenedor. Opciones de verduras: 40 g por opción establecida.",
            "Panela, Jamón y Tocino: Queso panela: 20 g por porción. Estándar: 1 rebanada de jamón (50 g) y 25 g de tocino (huevos con tocino: 50 g; sándwiches/ciabattas de jamón ahumado: 2 rebanadas).",
            "Lechuga Romana, Crutones y Salmas: La romana va al fondo como base para dar peso, volumen y vista. Crutones: 8 piezas. Verificar Galletas / Tostadas Salmas en salida.",
            "Sándwiches y Ciabattas: El pan se calienta y en el empaque se envuelven en papel aluminio."
        ),
        dishes = listOf(
            // 1. Desayunos y Huevos (5)
            RecipeDish(
                "vb_01", "Desayunos y Huevos", "Omelette de Espinaca y Champiñones",
                "Omelette de espinaca y champiñones con mix de hojas o papas a la francesa.", "Ref. Pág. 4",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Huevo (omelette)"),
                    IngredientGroup.VEGETALES to listOf("Espinaca", "Champiñones"),
                    IngredientGroup.GUARNICION to listOf("Mix de hojas (italiana, sangría, romana, zanahoria rallada, cubos de pepino y ranch en zigzag) o Papas a la francesa")
                )
            ),
            RecipeDish(
                "vb_02", "Desayunos y Huevos", "Omelette de Queso Crema, Espinaca y Acelga",
                "Omelette de queso crema con mix de espinaca y acelga.", "Ref. Pág. 6",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Huevo (omelette)"),
                    IngredientGroup.QUESO to listOf("Queso crema"),
                    IngredientGroup.VEGETALES to listOf("Mix de espinaca y acelga"),
                    IngredientGroup.GUARNICION to listOf("Mix de hojas (ranch en zigzag) o Papas a la francesa")
                )
            ),
            RecipeDish(
                "vb_03", "Desayunos y Huevos", "Tostado de Aguacate",
                "Pan ciabatta tostado con cama de aguacate salpimentado y 2 huevos estrellados.", "Ref. Pág. 7",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan ciabatta tostado"),
                    IngredientGroup.PROTEINA to listOf("Huevo estrellado (2 piezas)"),
                    IngredientGroup.VEGETALES to listOf("Cama de aguacate salpimentado", "Mix de hojas con zanahoria, pepino y ranch en zigzag")
                )
            ),
            RecipeDish(
                "vb_04", "Desayunos y Huevos", "Huevo con Jamón",
                "Huevos con jamón, plátano frito y frijoles refritos con queso panela.", "Ref. Pág. 8",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("Huevos", "Jamón (50 g)"),
                    IngredientGroup.QUESO to listOf("Queso panela (20 g)"),
                    IngredientGroup.GUARNICION to listOf("Plátano frito", "Frijoles refritos")
                )
            ),
            RecipeDish(
                "vb_05", "Desayunos y Huevos", "Huevos con Tocino",
                "Huevos con tocino, plátano frito y frijoles refritos con queso panela.", "Ref. Pág. 9",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("Huevos", "Tocino (50 g)"),
                    IngredientGroup.QUESO to listOf("Queso panela (20 g)"),
                    IngredientGroup.GUARNICION to listOf("Plátano frito", "Frijoles refritos")
                )
            ),
            // 2. Burritos, Wraps y Platos Fuertes (6)
            RecipeDish(
                "vb_06", "Burritos, Wraps y Platos Fuertes", "Burrito de Pechuga a la Plancha",
                "Base de frijoles, pechuga a la plancha, queso manchego, lechugas, zanahoria y ranch adentro.", "Ref. Pág. 1",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Tortilla de burrito", "Base de frijoles"),
                    IngredientGroup.PROTEINA to listOf("Pechuga a la plancha (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso manchego en lámina"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana y romana", "Zanahoria rallada"),
                    IngredientGroup.ADEREZO to listOf("Aderezo ranch (adentro)"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa")
                )
            ),
            RecipeDish(
                "vb_07", "Burritos, Wraps y Platos Fuertes", "Arrachera a la Plancha",
                "Arrachera a la plancha con papas a la francesa y arroz al vapor con ajonjolí.", "Ref. Pág. 2",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("Arrachera a la plancha (300 g crudo / 200 g cocido)"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa", "Arroz al vapor con ajonjolí")
                )
            ),
            RecipeDish(
                "vb_08", "Burritos, Wraps y Platos Fuertes", "Burrito de Arrachera",
                "Base de frijoles, arrachera, queso manchego, lechugas, zanahoria y ranch adentro.", "Ref. Pág. 3",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Tortilla de burrito", "Base de frijoles"),
                    IngredientGroup.PROTEINA to listOf("Arrachera (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso manchego en lámina"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana y romana", "Zanahoria rallada"),
                    IngredientGroup.ADEREZO to listOf("Aderezo ranch (adentro)"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa")
                )
            ),
            RecipeDish(
                "vb_09", "Burritos, Wraps y Platos Fuertes", "Pechuga a la Plancha",
                "Pechuga a la plancha con mix de verduras hervidas y arroz al vapor.", "Ref. Pág. 5",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("Pechuga a la plancha (300 g crudo / 200 g cocido)"),
                    IngredientGroup.GUARNICION to listOf("Mix de verduras: brócoli, zanahoria y calabaza italiana hervidas con finas hierbas", "Arroz al vapor")
                )
            ),
            RecipeDish(
                "vb_10", "Burritos, Wraps y Platos Fuertes", "Wrap de Hoja de Lechuga Romana — Pollo",
                "Hojas de lechuga romana fresca como tortilla, pechuga de pollo, tomate, zanahoria, pepino y ranch.", "Ficha Wraps",
                callout = "Armado: enrollar en forma de burrito y cortar a la mitad. Envuelto en papel aluminio para delivery.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Hojas de lechuga romana fresca (como tortilla)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga de pollo (130 g crudo / 100 g cocido)"),
                    IngredientGroup.VEGETALES to listOf("Rodajas de tomate", "Ralladura de zanahoria", "Rodajas de pepino"),
                    IngredientGroup.ADEREZO to listOf("Aderezo Ranch", "Finas hierbas"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa")
                )
            ),
            RecipeDish(
                "vb_11", "Burritos, Wraps y Platos Fuertes", "Wrap de Hoja de Lechuga Romana — Carne de Res",
                "Hojas de lechuga romana fresca como tortilla, carne de res, tomate, zanahoria, pepino y ranch.", "Ficha Wraps",
                callout = "Armado: enrollar en forma de burrito y cortar a la mitad. Envuelto en papel aluminio para delivery.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Hojas de lechuga romana fresca (como tortilla)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res (130 g crudo / 100 g cocido)"),
                    IngredientGroup.VEGETALES to listOf("Rodajas de tomate", "Ralladura de zanahoria", "Rodajas de pepino"),
                    IngredientGroup.ADEREZO to listOf("Aderezo Ranch", "Finas hierbas"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa")
                )
            ),
            // 3. Bowls, Contenedores y Tostadas (4)
            RecipeDish(
                "vb_12", "Bowls, Contenedores y Tostadas", "Arma Tu Poke Bowl",
                "Base de arroz/pasta (250 g) o lechuga (2/3 del contenedor), proteína al gusto y verduras.", "Ref. Pág. 10",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Arroz o pasta (250 g base)", "Lechuga (hasta 2/3 del contenedor)"),
                    IngredientGroup.PROTEINA to listOf("Proteína al gusto (130 g crudo / 100 g cocido)"),
                    IngredientGroup.VEGETALES to listOf("Opciones de verduras al armado (40 g por opción establecida)")
                )
            ),
            RecipeDish(
                "vb_13", "Bowls, Contenedores y Tostadas", "Contenedor de Pechuga al Chipotle",
                "Base de arroz blanco con ajonjolí, pico de gallo, elote, pollo al chipotle y aguacate.", "Ref. Pág. 11",
                callout = "Montaje: los ingredientes van colocados en las esquinas.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Arroz blanco con ajonjolí"),
                    IngredientGroup.PROTEINA to listOf("Pechuga de pollo al chipotle (150 g crudo / 100 g cocido)"),
                    IngredientGroup.VEGETALES to listOf("Pico de gallo", "Granos de elote amarillo", "Rodajas de aguacate"),
                    IngredientGroup.ADEREZO to listOf("Aderezo mayonesa chipotle")
                )
            ),
            RecipeDish(
                "vb_14", "Bowls, Contenedores y Tostadas", "Contenedor de Camarón al Chipotle",
                "Base de arroz blanco con ajonjolí, pico de gallo, elote, camarones al chipotle y aguacate.", "Ref. Pág. 12",
                callout = "Montaje: los ingredientes van colocados en las esquinas.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Arroz blanco con ajonjolí"),
                    IngredientGroup.PROTEINA to listOf("Camarones al chipotle (150 g crudo / 100 g cocido)"),
                    IngredientGroup.VEGETALES to listOf("Pico de gallo", "Granos de elote amarillo", "Rodajas de aguacate"),
                    IngredientGroup.ADEREZO to listOf("Aderezo mayonesa chipotle")
                )
            ),
            RecipeDish(
                "vb_15", "Bowls, Contenedores y Tostadas", "Tostadas de Panela y Pechuga",
                "Base de pico de gallo, cubos de panela al sartén, cubos de pechuga, guacamole y Tostadas Salmas.", "Ref. Pág. 14",
                callout = "Atención en salida: verificar que incluya Tostadas Salmas.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pico de gallo (tomate, cebolla y cilantro)"),
                    IngredientGroup.PROTEINA to listOf("Cubos de pechuga (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Cubos de panela al sartén (20 g)"),
                    IngredientGroup.GUARNICION to listOf("Guacamole (2 onzas)", "Tostadas Salmas")
                )
            ),
            // 4. Ensaladas y Boxes (7)
            RecipeDish(
                "vb_16", "Ensaladas y Boxes", "Vital Green Salad",
                "Mix de lechugas, uvas, panela, manzana, arándanos secos, aderezo de limón-miel y pollo.", "Ref. Pág. 13",
                callout = "Atención en salida: verificar que incluya Galletas Salmas.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Mix de lechugas (romana al fondo para peso, volumen y vista)"),
                    IngredientGroup.PROTEINA to listOf("Cubos de pechuga a la plancha (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Cubos mini de panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Mix de uvas", "Cubos de manzana", "Arándanos secos"),
                    IngredientGroup.ADEREZO to listOf("Limón, sal, pimienta, miel y aceite de oliva"),
                    IngredientGroup.GUARNICION to listOf("Galletas Salmas")
                )
            ),
            RecipeDish(
                "vb_17", "Ensaladas y Boxes", "Ensalada Pollo al Pesto",
                "Mix de lechugas, penne rigate, tomate, aguacate, pepino, granola/frutos secos, pollo y pesto.", "Ref. Pág. 15",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Mix de lechugas (romana al fondo)", "Pasta penne rigate"),
                    IngredientGroup.PROTEINA to listOf("Cubos de pechuga de pollo (130 g crudo / 100 g cocido)"),
                    IngredientGroup.VEGETALES to listOf("Cubos de tomate", "Cubos de aguacate", "Cubos de pepino", "Granola y frutos secos"),
                    IngredientGroup.ADEREZO to listOf("Salsa pesto (2 onzas)")
                )
            ),
            RecipeDish(
                "vb_18", "Ensaladas y Boxes", "Ensalada Chilli Chicken",
                "Pepino, zanahoria, cebolla morada, cebollín, chile quebrado en aderezo cremoso de soya-sriracha y pollo.", "Ref. Pág. 16",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Cuadros de pepino", "Ralladura de zanahoria", "Cebolla morada en juliana", "Cebollín picado"),
                    IngredientGroup.PROTEINA to listOf("Cubos de pechuga de pollo (130 g crudo / 100 g cocido, topping)"),
                    IngredientGroup.ADEREZO to listOf("Queso crema, media crema, soya y sriracha", "Chile quebrado", "Ajonjolí negro (decoración)")
                )
            ),
            RecipeDish(
                "vb_19", "Ensaladas y Boxes", "Ensalada Play Box",
                "Mix de lechugas, tomate, elote, panela, zanahoria, tocino, jamón de pavo, miel y pollo.", "Ref. Pág. 17",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Mix de lechugas (romana al fondo)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga en cubos (130 g crudo / 100 g cocido)", "Jamón de pavo (1 rebanada / 50 g)", "Tocino frito (25 g)"),
                    IngredientGroup.QUESO to listOf("Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Tomate", "Granos de elote amarillo", "Zanahoria rallada"),
                    IngredientGroup.ADEREZO to listOf("Miel")
                )
            ),
            RecipeDish(
                "vb_20", "Ensaladas y Boxes", "Ensalada Smart Box",
                "Base arroz al vapor, zanahoria, calabaza, brócoli, aderezo mil islas y fajitas de pechuga.", "Ref. Pág. 18",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Arroz al vapor"),
                    IngredientGroup.PROTEINA to listOf("Fajitas de pechuga a la plancha (130 g crudo / 100 g cocido)"),
                    IngredientGroup.VEGETALES to listOf("Zanahoria", "Calabaza", "Brócoli"),
                    IngredientGroup.ADEREZO to listOf("Aderezo mil islas")
                )
            ),
            RecipeDish(
                "vb_21", "Ensaladas y Boxes", "Ensalada Prote Box",
                "Mix de lechugas, aguacate, tomate cherry, panela, piña asada, mostaza miel y arrachera.", "Ref. Pág. 19",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Mix de lechugas (romana al fondo)"),
                    IngredientGroup.PROTEINA to listOf("Arrachera (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Aguacate", "Tomate cherry", "Piña asada"),
                    IngredientGroup.ADEREZO to listOf("Aderezo mostaza miel")
                )
            ),
            RecipeDish(
                "vb_22", "Ensaladas y Boxes", "Ensalada Vital Box",
                "Mix de lechugas, pasta, zanahoria, pepino, aguacate, frutos secos, panela, crutones, ranch y pollo.", "Ref. Pág. 20",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Mix de lechugas (romana al fondo)", "Pasta"),
                    IngredientGroup.PROTEINA to listOf("Cubos de pechuga a la plancha (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Ralladura de zanahoria", "Cubos de pepino", "Aguacate", "Frutos secos", "Crutones (8 piezas)"),
                    IngredientGroup.ADEREZO to listOf("Aderezo ranch")
                )
            ),
            // 5. Sándwiches y Ciabattas (6)
            RecipeDish(
                "vb_23", "Sándwiches y Ciabattas", "Sándwich de Pechuga de Pollo",
                "Pan Oroweat caliente, mayo de la casa, lechuga, tomate, zanahoria, manchego, americano, manzana y pollo.", "Ref. Pág. 21",
                callout = "El pan se calienta y se envuelve en papel aluminio.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Oroweat (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga en fajitas (*150 g en crudo)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso americano"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Zanahoria rallada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Mayo de la casa")
                )
            ),
            RecipeDish(
                "vb_24", "Sándwiches y Ciabattas", "Sándwich de Arrachera",
                "Pan Oroweat caliente, mayo de la casa, lechuga, tomate, zanahoria, manchego, americano, manzana y arrachera.", "Ref. Pág. 22",
                callout = "El pan se calienta y se envuelve en papel aluminio.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Oroweat (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Arrachera en fajitas (*150 g en crudo)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso americano"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Zanahoria rallada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Mayo de la casa")
                )
            ),
            RecipeDish(
                "vb_25", "Sándwiches y Ciabattas", "Sándwich de Jamón Ahumado",
                "Pan Oroweat caliente, mayo, lechuga, tomate, zanahoria, quesos, manzana y 2 rebanadas de jamón ahumado.", "Ref. Pág. 23",
                callout = "El pan se calienta y se envuelve en papel aluminio.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Oroweat (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Jamón ahumado (2 rebanadas / 100 g)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso americano"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Zanahoria rallada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Mayo de la casa")
                )
            ),
            RecipeDish(
                "vb_26", "Sándwiches y Ciabattas", "Ciabatta de Pechuga a la Plancha",
                "Ciabatta con aceite de oliva, lechuga, tomate, cebolla caramelizada, manchego, panela, manzana, aderezo y pollo.", "Ref. Pág. 24",
                callout = "El pan se calienta y se envuelve en papel aluminio.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan ciabatta con aceite de oliva (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga a la plancha en fajitas (*150 g en crudo)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Cebolla caramelizada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Aderezo")
                )
            ),
            RecipeDish(
                "vb_27", "Sándwiches y Ciabattas", "Ciabatta de Arrachera",
                "Ciabatta con aceite de oliva, lechuga, tomate, cebolla caramelizada, manchego, panela, manzana, aderezo y arrachera.", "Ref. Pág. 25",
                callout = "El pan se calienta y se envuelve en papel aluminio.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan ciabatta con aceite de oliva (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Arrachera en fajitas (*150 g en crudo)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Cebolla caramelizada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Aderezo")
                )
            ),
            RecipeDish(
                "vb_28", "Sándwiches y Ciabattas", "Ciabatta de Jamón Ahumado",
                "Ciabatta con aceite de oliva, lechuga, tomate, cebolla caramelizada, manchego, panela, manzana, aderezo y jamón.", "Ref. Pág. 26",
                callout = "El pan se calienta y se envuelve en papel aluminio.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan ciabatta con aceite de oliva (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Jamón ahumado (2 rebanadas / 100 g)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Cebolla caramelizada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Aderezo")
                )
            )
        )
    )

    val boxBurguer = BrandRecipeBook(
        brand = RecipeBrandId.BOX_BURGUER,
        title = "Recetario Visual — Box Burguer",
        subtitle = "Guía de armado, gramajes, cocción y empaque para los 25 platillos y bebidas.",
        generalRules = listOf(
            "Pan y Aderezo: Calentar el pan correcto (brioche, parrillero o súper bimbollo) por ambos lados (caliente, no quemado) y cubrir ambas tapas con suficiente mayonesa de la casa.",
            "Orden de armado de hamburguesa: 1) Lechuga italiana o sangría → 2) 2 rodajas de tomate → 3) Carne → 4) Quesos gratinados → 5) Jamón y tocino frito (25 g / 1/2 lonja) → 6) Cebolla caramelizada → 7) Cerrar.",
            "Empaque Hamburguesas: Americana y Clásica/Sencilla en empaque de unicel; las demás en empaque transparente 14×15. Todos los pedidos salen en bolsa de cartón No. 20.",
            "Hot Dogs: Envueltos en aluminio con papas a la francesa (200 g crudo / 150 g cocida) + limón pimienta + 2 sobres de catsup.",
            "Papas Individuales: 200 g crudo / 150 g cocida + limón pimienta + 2 sobres de catsup. Papa gajo y francesa individuales llevan 1 oz de queso amarillo derretido."
        ),
        dishes = listOf(
            // 1. Hamburguesas (10)
            RecipeDish("bb_01", "Hamburguesas", "Parmesano \"Box\" Burguer",
                "Pan Brioche de parmesano, res, quesos gratinados, parmesano adentro y afuera, jamón y tocino.", "Ref. Pág. 14",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Brioche Artesanal de parmesano (caliente)", "Queso parmesano en polvo (topping)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res", "Jamón de pavo (cocido)", "Tocino frito (25 g / 1/2 lonja)"),
                    IngredientGroup.QUESO to listOf("Queso americano (1 rebanada gratinado)", "Queso mozzarella (blanco gratinado)", "Queso parmesano en polvo (adentro)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana (1 hoja)", "Tomate (2 rodajas)", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa (ambas tapas)"),
                    IngredientGroup.GUARNICION to listOf("Empaque transparente 14×15", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_02", "Hamburguesas", "Garlic \"Box\" Burguer",
                "Pan Brioche de ajo caliente, res, quesos gratinados, jamón, tocino y mayonesa con ajo picado.", "Ref. Pág. 15",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Brioche Artesanal de ajo (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res", "Jamón de pavo (cocido)", "Tocino frito (25 g / 1/2 lonja)"),
                    IngredientGroup.QUESO to listOf("Queso americano (1 rebanada gratinado)", "Queso mozzarella (blanco gratinado)"),
                    IngredientGroup.VEGETALES to listOf("Ajo picado (topping)", "Lechuga italiana (1 hoja)", "Tomate (2 rodajas)", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa con ajo picado (ambas tapas)"),
                    IngredientGroup.GUARNICION to listOf("Empaque transparente 14×15", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_03", "Hamburguesas", "Hamburguesa Mexicana",
                "Pan parrillero, res, 50 g chorizo chiapaneco frito, quesos gratinados, chile en vinagre y toque secreto.", "Ref. Pág. 16",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan parrillero (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res", "Chorizo chiapaneco frito (50 g crudo)"),
                    IngredientGroup.QUESO to listOf("Queso americano (gratinado)", "Queso mozzarella (blanco gratinado)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana (1 hoja)", "Jitomate (2 rodajas)", "Chile en vinagre", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa", "Toque secreto de Box Burguer"),
                    IngredientGroup.GUARNICION to listOf("Empaque transparente 14×15", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_04", "Hamburguesas", "Hamburguesa 3 Quesos",
                "Pan parrillero, res, doble queso americano y mozzarella gratinados, cebolla caramelizada y toque secreto.", "Ref. Pág. 17",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan parrillero (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res"),
                    IngredientGroup.QUESO to listOf("Doble queso americano (gratinado)", "Queso mozzarella (blanco gratinado)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana (1 hoja)", "Jitomate (2 rodajas)", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa", "Toque secreto de Box Burguer"),
                    IngredientGroup.GUARNICION to listOf("Empaque transparente 14×15", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_05", "Hamburguesas", "Hamburguesa Hawaiana",
                "Pan parrillero, res, 1 rodaja entera de piña al grill, quesos gratinados y toque secreto.", "Ref. Pág. 18",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan parrillero (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res"),
                    IngredientGroup.QUESO to listOf("Queso americano (gratinado)", "Queso mozzarella (blanco gratinado)"),
                    IngredientGroup.VEGETALES to listOf("1 rodaja entera de piña al grill", "Lechuga italiana (1 hoja)", "Jitomate (2 rodajas)", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa", "Toque secreto de Box Burguer"),
                    IngredientGroup.GUARNICION to listOf("Empaque transparente 14×15", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_06", "Hamburguesas", "Hamburguesa Doble Especial",
                "Pan parrillero, doble carne de res, quesos gratinados y toque secreto.", "Ref. Pág. 19",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan parrillero (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Doble carne de res (2 piezas)"),
                    IngredientGroup.QUESO to listOf("Queso americano (gratinado)", "Queso mozzarella (blanco gratinado)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana (1 hoja)", "Jitomate (2 rodajas)", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa", "Toque secreto de Box Burguer"),
                    IngredientGroup.GUARNICION to listOf("Empaque transparente 14×15", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_07", "Hamburguesas", "San Francisco Burguer",
                "Pan brioche, res, quesos gratinados, 100 g de papas a la francesa adentro, pepinillos y chile en vinagre.", "Ref. Pág. 20",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan brioche (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res"),
                    IngredientGroup.QUESO to listOf("Queso americano (gratinado)", "Queso mozzarella (blanco gratinado)"),
                    IngredientGroup.VEGETALES to listOf("100 g papas a la francesa adentro (con parmesano y limón pimienta)", "Lechuga italiana", "Jitomate (2 rodajas)", "Pepinillos", "Chile en vinagre", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa (ambas tapas)"),
                    IngredientGroup.GUARNICION to listOf("Empaque transparente 14×15", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_08", "Hamburguesas", "Oklahoma Burguer",
                "Pan brioche, res, quesos gratinados, pepinillos, chile en vinagre, cebolla caramelizada y toque secreto.", "Ref. Pág. 21",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan brioche (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res"),
                    IngredientGroup.QUESO to listOf("Queso americano (gratinado)", "Queso mozzarella (blanco gratinado)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana (1 hoja)", "Jitomate (2 rodajas)", "Pepinillos", "Chile en vinagre", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa", "Toque secreto de Box Burguer"),
                    IngredientGroup.GUARNICION to listOf("Empaque transparente 14×15", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_09", "Hamburguesas", "Hamburguesa Americana",
                "Pan brioche, res, quesos gratinados, cebolla caramelizada, salsa BBQ y mayonesa.", "Ref. Pág. 22",
                callout = "Empaque especial: sale en contenedor de unicel (no en 14×15).",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan brioche (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res"),
                    IngredientGroup.QUESO to listOf("Queso americano (gratinado)", "Queso mozzarella (blanco gratinado)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa", "Salsa BBQ"),
                    IngredientGroup.GUARNICION to listOf("Empaque de unicel", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_10", "Hamburguesas", "Hamburguesa Clásica (Sencilla)",
                "Pan Súper Bimbollo, res, jamón cocido, queso americano, vegetales y toque secreto.", "Ref. Pág. 23",
                callout = "Empaque especial: sale en contenedor de unicel (no en 14×15).",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Súper Bimbollo (caliente)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res", "Jamón (cocido)"),
                    IngredientGroup.QUESO to listOf("Queso americano (1 rebanada gratinado)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana (1 hoja)", "Tomate (2 rodajas)", "Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa de la casa", "Toque secreto de Box Burguer"),
                    IngredientGroup.GUARNICION to listOf("Empaque de unicel", "Bolsa cartón No. 20")
                )
            ),
            // 2. Hot Dogs (4)
            RecipeDish("bb_11", "Hot Dogs", "Hot Dog Salchicha de Res (Tangamanga)",
                "Pan Media Noche, salchicha de res Tangamanga, mozzarella derretido, tocino y cebolla caramelizada.", "Ref. Pág. 1",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Media Noche"),
                    IngredientGroup.PROTEINA to listOf("Salchicha de res Tangamanga", "Tocino en su interior"),
                    IngredientGroup.QUESO to listOf("Queso mozzarella (blanco derretido)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla caramelizada"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (200 g crudo / 150 g cocida + limón pimienta)", "2 sobres de catsup", "Envuelto en aluminio", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_12", "Hot Dogs", "Hot Dog JUMBO",
                "Pan Jumbo Wonder, salchicha JUMBO, salsa BBQ, cebolla caramelizada, mozzarella y tocino.", "Ref. Pág. 2",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Jumbo Wonder"),
                    IngredientGroup.PROTEINA to listOf("Salchicha JUMBO", "Trozos de tocino"),
                    IngredientGroup.QUESO to listOf("Queso mozzarella (blanco derretido)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla caramelizada"),
                    IngredientGroup.ADEREZO to listOf("Salsa BBQ"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (200 g crudo / 150 g cocida + limón pimienta)", "2 sobres de catsup", "Envuelto en aluminio", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_13", "Hot Dogs", "Dogo Especial",
                "Salchicha de pavo rellena de mozzarella y envuelta en tocino, cebolla caramelizada, tomate y guacamole.", "Ref. Pág. 3",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan de hot dog"),
                    IngredientGroup.PROTEINA to listOf("Salchicha de pavo", "Envuelta en tocino"),
                    IngredientGroup.QUESO to listOf("Queso mozzarella (blanco, relleno)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla caramelizada", "Tomate"),
                    IngredientGroup.ADEREZO to listOf("Salsa de guacamole"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (200 g crudo / 150 g cocida + limón pimienta)", "2 sobres de catsup", "Envuelto en aluminio", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_14", "Hot Dogs", "Dogo Callejero",
                "Salchicha para asar rellena de mozzarella y envuelta en tocino, guacamole y salsa Oklahoma.", "Ref. Pág. 4",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan de hot dog"),
                    IngredientGroup.PROTEINA to listOf("Salchicha para asar", "Envuelta en tocino"),
                    IngredientGroup.QUESO to listOf("Queso mozzarella (blanco, relleno)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla caramelizada", "Tomate"),
                    IngredientGroup.ADEREZO to listOf("Salsa guacamole", "Salsa Oklahoma"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (200 g crudo / 150 g cocida + limón pimienta)", "2 sobres de catsup", "Envuelto en aluminio", "Bolsa cartón No. 20")
                )
            ),
            // 3. Alitas y Boneless (2)
            RecipeDish("bb_15", "Alitas y Boneless", "Boneless",
                "250 g en crudo de pechuga boneless crujientes, generosamente salseadas.", "Ref. Pág. 5",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("Boneless de pollo (250 g en crudo)"),
                    IngredientGroup.ADEREZO to listOf("Salsa: BBQ, Mango Habanero, Original Hot o Limón Pimienta", "1 oz de aderezo Ranch"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("150 g papa a la francesa cocida", "1 sobre de catsup", "Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_16", "Alitas y Boneless", "Alitas",
                "250 g en crudo de alitas doradas, generosamente salseadas.", "Ref. Pág. 6",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("Alitas de pollo (250 g en crudo)"),
                    IngredientGroup.ADEREZO to listOf("Salsa: BBQ, Mango Habanero, Original Hot o Limón Pimienta", "1 oz de aderezo Ranch"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("150 g papa a la francesa cocida", "1 sobre de catsup", "Bolsa cartón No. 20")
                )
            ),
            // 4. Botanas, Papas y Nachos (7)
            RecipeDish("bb_17", "Botanas, Papas y Nachos", "Aros de Cebolla",
                "150 g de aros de cebolla dorados y crujientes con queso americano y catsup.", "Ref. Pág. 7",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Aros de cebolla crujientes (150 g)"),
                    IngredientGroup.QUESO to listOf("Queso americano (amarillo)"),
                    IngredientGroup.ADEREZO to listOf("Catsup"),
                    IngredientGroup.GUARNICION to listOf("Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_18", "Botanas, Papas y Nachos", "Papas Crisscut",
                "200 g crudo / 150 g cocida con limón pimienta, queso americano y 2 sobres de catsup.", "Ref. Pág. 8",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Papas crisscut (200 g crudo / 150 g cocida)"),
                    IngredientGroup.QUESO to listOf("Queso americano (amarillo)"),
                    IngredientGroup.ADEREZO to listOf("Toque limón pimienta", "2 sobres de catsup"),
                    IngredientGroup.GUARNICION to listOf("Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_19", "Botanas, Papas y Nachos", "Dedos de Queso (5 Piezas)",
                "5 piezas de dedos de queso mozzarella empanizados con queso amarillo y catsup.", "Ref. Pág. 9",
                groups = linkedMapOf(
                    IngredientGroup.QUESO to listOf("5 dedos de queso mozzarella (blanco)", "Queso americano (acompañamiento)"),
                    IngredientGroup.ADEREZO to listOf("Catsup"),
                    IngredientGroup.GUARNICION to listOf("Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_20", "Botanas, Papas y Nachos", "Nachos Sencillos",
                "Tostitos Elote Originales con salsa de frijoles, quesos, pico de gallo y jalapeños.", "Ref. Pág. 10",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Tostitos Elote Originales"),
                    IngredientGroup.QUESO to listOf("Queso americano (amarillo)", "Queso mozzarella (blanco)"),
                    IngredientGroup.VEGETALES to listOf("Pico de gallo (tomate, cebolla y cilantro)", "Chiles jalapeños en vinagre"),
                    IngredientGroup.ADEREZO to listOf("Salsa de frijoles"),
                    IngredientGroup.GUARNICION to listOf("Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_21", "Botanas, Papas y Nachos", "Nachos Especiales",
                "Tostitos Elote Originales con 150 g de arrachera en trozo, frijoles, quesos, pico de gallo y jalapeños.", "Ref. Pág. 13",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Tostitos Elote Originales"),
                    IngredientGroup.PROTEINA to listOf("Arrachera en trozo (150 g en crudo)"),
                    IngredientGroup.QUESO to listOf("Queso americano (amarillo)", "Queso mozzarella (blanco)"),
                    IngredientGroup.VEGETALES to listOf("Pico de gallo", "Chiles jalapeños en vinagre"),
                    IngredientGroup.ADEREZO to listOf("Salsa de frijoles"),
                    IngredientGroup.GUARNICION to listOf("Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_22", "Botanas, Papas y Nachos", "Papas Gajo",
                "200 g crudo / 150 g cocida con limón pimienta, 1 oz de queso amarillo derretido y 2 sobres de catsup.", "Ref. Pág. 11",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Papas gajo (200 g crudo / 150 g cocida)"),
                    IngredientGroup.QUESO to listOf("1 oz de queso americano (amarillo) derretido"),
                    IngredientGroup.ADEREZO to listOf("Toque limón pimienta", "2 sobres de catsup"),
                    IngredientGroup.GUARNICION to listOf("Bolsa cartón No. 20")
                )
            ),
            RecipeDish("bb_23", "Botanas, Papas y Nachos", "Papas a la Francesa",
                "200 g crudo / 150 g cocida con limón pimienta, 1 oz de queso amarillo derretido y 2 sobres de catsup.", "Ref. Pág. 12",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Papas a la francesa (200 g crudo / 150 g cocida)"),
                    IngredientGroup.QUESO to listOf("1 oz de queso americano (amarillo) derretido"),
                    IngredientGroup.ADEREZO to listOf("Toque limón pimienta", "2 sobres de catsup"),
                    IngredientGroup.GUARNICION to listOf("Bolsa cartón No. 20")
                )
            ),
            // 5. Bebidas (2)
            RecipeDish("bb_24", "Bebidas (16 oz)", "Malteadas (16 oz)",
                "Malteada cremosa de fresa, chocolate o vainilla en vaso de 16 oz.", "Ref. Agregado",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("150 ml de leche", "200 g de hielo", "Vaso de 16 oz"),
                    IngredientGroup.ADEREZO to listOf("1 scoop de sabor (fresa, chocolate o vainilla)", "1 scoop de azúcar")
                )
            ),
            RecipeDish("bb_25", "Bebidas (16 oz)", "Sodas Italianas (16 oz)",
                "Soda refrescante de frutos rojos, manzana verde, mango o fresa con perlas y Sprite.", "Ref. Agregado",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Sprite (topeo)", "Hielo", "Vaso de 16 oz"),
                    IngredientGroup.VEGETALES to listOf("Perlas de sabor (uva o existentes)", "Fruta según el sabor"),
                    IngredientGroup.ADEREZO to listOf("1 oz de jarabe de sabor (frutos rojos, manzana verde, mango o fresa)")
                )
            )
        )
    )
}
