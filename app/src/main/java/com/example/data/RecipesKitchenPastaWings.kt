package com.example.data

object RecipesKitchenPastaWings {

    val kitchenBox = BrandRecipeBook(
        brand = RecipeBrandId.KITCHEN_BOX,
        title = "Recetario Visual — Kitchen Box",
        subtitle = "Guía de armado, gramajes, montaje y empaque para los 22 platillos, adicionales y bebidas.",
        generalRules = listOf(
            "Especialidades bañadas (Entomatadas, Enfrijoladas, Enmoladas y Veracruzanas): las 4 tortillas van pochadas en aceite.",
            "Sándwiches y Chapatas (Vital Box): el pan se calienta, se envuelve en aluminio y lleva papas a la francesa (limón pimienta + 2 sobres catsup).",
            "Chilaquiles y Extras: Base de 7×7 liso a 3/4 de totopos + 220 ml de salsa + 50 g pollo desmenuzado. Extras: huevo (2 pzas), queso 20 g, aguacate estándar, arrachera o pechuga 130 g crudo / 100 g cocido.",
            "Adicionales de carta: Puré de papa, papas a la francesa, papa gajo, frijoles refritos y ensalada simple son de 200 g cada uno."
        ),
        extraBannerTitle = "Servicio Obligatorio en Todos los Platillos de Comida",
        extraBannerText = "Todo platillo de comida debe incluir: salsa picante del día, 3 tortillas, 2 servilletas y 1 tenedor.",
        dishes = listOf(
            // 1. Desayunos (6)
            RecipeDish("kb_01", "Desayunos", "Chilaquiles Rojos",
                "Contenedor 7×7 liso a 3/4 de totopos con 220 ml salsa roja, 50 g pollo, queso Chiapas, crema y cebolla.", "Desayunos",
                callout = "Extras opcionales: huevo (2 pzas), queso (20 g), aguacate, arrachera o pechuga (130 g crudo / 100 g cocido).",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Totopos en contenedor 7×7 liso a 3/4"),
                    IngredientGroup.PROTEINA to listOf("Pollo desmenuzado (50 g base)"),
                    IngredientGroup.QUESO to listOf("Queso Chiapas (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla morada picada finamente", "Cilantro picado (decoración)"),
                    IngredientGroup.ADEREZO to listOf("Salsa roja de chilaquiles (220 ml)", "Crema ácida (20 ml)")
                )
            ),
            RecipeDish("kb_02", "Desayunos", "Chilaquiles Verdes",
                "Contenedor 7×7 liso a 3/4 de totopos con 220 ml salsa verde, 50 g pollo, queso Chiapas, crema y cebolla.", "Desayunos",
                callout = "Extras opcionales: huevo (2 pzas), queso (20 g), aguacate, arrachera o pechuga (130 g crudo / 100 g cocido).",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Totopos en contenedor 7×7 liso a 3/4"),
                    IngredientGroup.PROTEINA to listOf("Pollo desmenuzado (50 g base)"),
                    IngredientGroup.QUESO to listOf("Queso Chiapas (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla morada picada finamente", "Cilantro picado (decoración)"),
                    IngredientGroup.ADEREZO to listOf("Salsa verde de chilaquiles (220 ml)", "Crema ácida (20 ml)")
                )
            ),
            RecipeDish("kb_03", "Desayunos", "Sándwich de Pollo",
                "Receta Vital Box: Pan Oroweat caliente en aluminio, mayo, vegetales, quesos, manzana y pollo.", "Desayunos",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Oroweat (caliente; en aluminio)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga de pollo en fajitas (150 g crudo)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso americano"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Zanahoria rallada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Mayo de la casa"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (limón pimienta + 2 sobres catsup)")
                )
            ),
            RecipeDish("kb_04", "Desayunos", "Sándwich de Res",
                "Receta Vital Box: Pan Oroweat caliente en aluminio, mayo, vegetales, quesos, manzana y arrachera.", "Desayunos",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Oroweat (caliente; en aluminio)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res / arrachera en fajitas (150 g crudo)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso americano"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Zanahoria rallada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Mayo de la casa"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (limón pimienta + 2 sobres catsup)")
                )
            ),
            RecipeDish("kb_05", "Desayunos", "Chapata (Ciabatta) de Res",
                "Pan ciabatta con aceite de oliva caliente en aluminio, vegetales, quesos, manzana y arrachera.", "Desayunos",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan ciabatta con aceite de oliva (caliente; en aluminio)"),
                    IngredientGroup.PROTEINA to listOf("Res / arrachera en fajitas (150 g crudo)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Cebolla caramelizada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Aderezo de la casa"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (limón pimienta + 2 sobres catsup)")
                )
            ),
            RecipeDish("kb_06", "Desayunos", "Chapata (Ciabatta) de Pollo",
                "Pan ciabatta con aceite de oliva caliente en aluminio, vegetales, quesos, manzana y pollo.", "Desayunos",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan ciabatta con aceite de oliva (caliente; en aluminio)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga a la plancha en fajitas (150 g crudo)"),
                    IngredientGroup.QUESO to listOf("Queso manchego", "Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana", "Tomate", "Cebolla caramelizada", "Manzana"),
                    IngredientGroup.ADEREZO to listOf("Aderezo de la casa"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (limón pimienta + 2 sobres catsup)")
                )
            ),
            // 2. Especialidades (4)
            RecipeDish("kb_07", "Especialidades", "Entomatadas de Panela",
                "4 tortillas pochadas rellenas de panela a la plancha, bañadas en salsa roja con crema y Knorr Suiza.", "Especialidades",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("4 tortillas de maíz (pochadas en aceite)"),
                    IngredientGroup.QUESO to listOf("Queso panela a la plancha (relleno)", "Queso Chiapas desmoronado (arriba)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla picada", "Cilantro picado"),
                    IngredientGroup.ADEREZO to listOf("Salsa roja con crema ácida y Knorr Suiza", "Crema ácida (arriba)"),
                    IngredientGroup.GUARNICION to listOf("Frijoles refritos", "Arroz simple", "Servicio: salsa picante, 3 tortillas, 2 servilletas, tenedor")
                )
            ),
            RecipeDish("kb_08", "Especialidades", "Enfrijoladas de Pechuga",
                "4 tortillas pochadas rellenas de pechuga (25 g c/u = 100 g), espejo y baño de salsa de frijoles.", "Especialidades",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("4 tortillas de maíz (pochadas en aceite)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga de pollo deshebrada (25 g × 4 = 100 g)"),
                    IngredientGroup.QUESO to listOf("Queso Chiapas desmoronado (arriba)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla picada", "Cilantro picado"),
                    IngredientGroup.ADEREZO to listOf("Espejo y baño de salsa de frijoles (crema + Knorr Suiza)", "Crema ácida (arriba)"),
                    IngredientGroup.GUARNICION to listOf("Frijoles refritos", "Arroz simple", "Servicio: salsa picante, 3 tortillas, 2 servilletas, tenedor")
                )
            ),
            RecipeDish("kb_09", "Especialidades", "Enmoladas",
                "4 tortillas pochadas rellenas de pechuga (100 g total), espejo y baño de mole oaxaqueño.", "Especialidades",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("4 tortillas de maíz (pochadas en aceite)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga de pollo deshebrada (25 g × 4 = 100 g)"),
                    IngredientGroup.QUESO to listOf("Queso Chiapas desmoronado (arriba)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla picada", "Cilantro picado"),
                    IngredientGroup.ADEREZO to listOf("Mole oaxaqueño (diluir con agua si está reseco)", "Crema ácida (arriba)"),
                    IngredientGroup.GUARNICION to listOf("Frijoles refritos", "Arroz simple", "Servicio: salsa picante, 3 tortillas, 2 servilletas, tenedor")
                )
            ),
            RecipeDish("kb_10", "Especialidades", "Veracruzanas",
                "4 tortillas pochadas con pollo (100 g), salsa de frijoles, chorizo frito, cebolla y jalapeño frito.", "Especialidades",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("4 tortillas de maíz (pochadas en aceite)"),
                    IngredientGroup.PROTEINA to listOf("Pechuga de pollo (25 g × 4 = 100 g)", "Chorizo frito (topping superior)"),
                    IngredientGroup.QUESO to listOf("Queso Chiapas desmoronado (arriba)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla frita", "Rajas de jalapeño frito", "Cebolla picada y cilantro"),
                    IngredientGroup.ADEREZO to listOf("Salsa de frijoles (crema + Knorr Suiza)", "Crema ácida (arriba)"),
                    IngredientGroup.GUARNICION to listOf("Frijoles refritos", "Arroz simple", "Servicio: salsa picante, 3 tortillas, 2 servilletas, tenedor")
                )
            ),
            // 3. Comidas (8)
            RecipeDish("kb_11", "Comidas", "Albóndigas de Res con Arroz",
                "4 piezas de albóndiga de res en guiso espeso (semi secas), arroz y frijoles.", "Comidas",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("4 albóndigas de res en guiso espeso"),
                    IngredientGroup.GUARNICION to listOf("200 g de arroz simple", "Frijoles refritos", "Servicio completo")
                )
            ),
            RecipeDish("kb_12", "Comidas", "Mole Oaxaqueño con Pollo",
                "Pollo corte americano (pierna y muslo) en espejo y baño de mole oaxaqueño.", "Comidas",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("Pollo corte americano (pierna y muslo)"),
                    IngredientGroup.ADEREZO to listOf("Espejo y baño de mole oaxaqueño (diluir si está reseco)"),
                    IngredientGroup.GUARNICION to listOf("200 g de arroz simple", "Frijoles refritos", "Servicio completo")
                )
            ),
            RecipeDish("kb_13", "Comidas", "Tiras de Res a la Mexicana",
                "130 g de carne de res en fajitas guisadas en salsa a la mexicana.", "Comidas",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("Carne de res en fajitas (130 g)"),
                    IngredientGroup.ADEREZO to listOf("Salsa a la mexicana (jitomate, cebolla y chile)"),
                    IngredientGroup.GUARNICION to listOf("200 g de arroz simple", "Frijoles refritos", "Servicio completo")
                )
            ),
            RecipeDish("kb_14", "Comidas", "Chuleta de Cerdo Frita",
                "1 chuleta de cerdo frita dorada al momento con puré, arroz y frijoles.", "Comidas",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("1 pieza de chuleta de cerdo frita"),
                    IngredientGroup.GUARNICION to listOf("Puré de papa (200 g)", "Arroz simple (200 g)", "Frijoles refritos", "Servicio completo")
                )
            ),
            RecipeDish("kb_15", "Comidas", "Club Sándwich",
                "Dos niveles: jamón + vegetales / pollo + chile en vinagre, cortado en cuartos con papas.", "Comidas",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan de caja tostado (3 rebanadas, en cuartos)"),
                    IngredientGroup.PROTEINA to listOf("Nivel 1: Jamón", "Nivel 2: Pollo"),
                    IngredientGroup.VEGETALES to listOf("Nivel 1: Lechuga y vegetales", "Nivel 2: Chile en vinagre"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (limón pimienta + 2 catsup)", "Servilletas y tenedor")
                )
            ),
            RecipeDish("kb_16", "Comidas", "Pasta Penne",
                "Pasta penne en salsa pomodoro con parmesano, fajitas de pollo y 10 crutones de ajo.", "Comidas",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pasta penne"),
                    IngredientGroup.PROTEINA to listOf("Fajitas de pollo (100 g)"),
                    IngredientGroup.QUESO to listOf("Queso parmesano"),
                    IngredientGroup.VEGETALES to listOf("10 piezas de crutones de ajo"),
                    IngredientGroup.ADEREZO to listOf("Salsa pomodoro")
                )
            ),
            RecipeDish("kb_17", "Comidas", "Contenedor de Arroz",
                "Misma receta que Contenedor de Pollo al Chipotle de Vital Box.", "Comidas",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Arroz blanco con ajonjolí"),
                    IngredientGroup.PROTEINA to listOf("Pechuga de pollo (150 g crudo / 100 g cocido)"),
                    IngredientGroup.VEGETALES to listOf("Pico de gallo", "Granos de elote amarillo", "Rodajas de aguacate"),
                    IngredientGroup.ADEREZO to listOf("Mayonesa chipotle (o teriyaki si indica comanda)")
                )
            ),
            RecipeDish("kb_18", "Comidas", "Ensalada Kitchen Box",
                "Misma receta que Ensalada Vital Box (romana al fondo, pasta, panela, pollo, crutones y ranch).", "Comidas",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Mix de lechugas (romana al fondo)", "Pasta"),
                    IngredientGroup.PROTEINA to listOf("Cubos de pechuga a la plancha (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso panela (20 g)"),
                    IngredientGroup.VEGETALES to listOf("Zanahoria rallada", "Cubos de pepino", "Aguacate", "Frutos secos", "8 crutones"),
                    IngredientGroup.ADEREZO to listOf("Aderezo ranch")
                )
            ),
            // 4. Cenas (4)
            RecipeDish("kb_19", "Cenas", "Quesadilla Gigante de Res",
                "Tortilla de harina gigante con 100 g quesillo, 100 g carne de res y cebolla.", "Cenas",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Tortilla de harina gigante"),
                    IngredientGroup.PROTEINA to listOf("Carne de res cocida (100 g)"),
                    IngredientGroup.QUESO to listOf("Quesillo (100 g)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla picada"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa", "Salsa y limones")
                )
            ),
            RecipeDish("kb_20", "Cenas", "Quesadilla Gigante de Pechuga",
                "Tortilla de harina gigante con 100 g quesillo, 100 g pechuga y cebolla.", "Cenas",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Tortilla de harina gigante"),
                    IngredientGroup.PROTEINA to listOf("Pechuga de pollo cocida (100 g)"),
                    IngredientGroup.QUESO to listOf("Quesillo (100 g)"),
                    IngredientGroup.VEGETALES to listOf("Cebolla picada"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa", "Salsa y limones")
                )
            ),
            RecipeDish("kb_21", "Cenas", "Burrito de Res",
                "Mismo que Vital Box: base de frijoles, arrachera, manchego, lechugas, zanahoria y ranch.", "Cenas",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Tortilla de burrito", "Base de frijoles"),
                    IngredientGroup.PROTEINA to listOf("Res / arrachera (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso manchego en lámina"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana y romana", "Zanahoria rallada"),
                    IngredientGroup.ADEREZO to listOf("Aderezo ranch (adentro)"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (limón pimienta + 2 catsup)")
                )
            ),
            RecipeDish("kb_22", "Cenas", "Burrito de Pechuga",
                "Mismo que Vital Box: base de frijoles, pechuga, manchego, lechugas, zanahoria y ranch.", "Cenas",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Tortilla de burrito", "Base de frijoles"),
                    IngredientGroup.PROTEINA to listOf("Pechuga a la plancha (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso manchego en lámina"),
                    IngredientGroup.VEGETALES to listOf("Lechuga italiana y romana", "Zanahoria rallada"),
                    IngredientGroup.ADEREZO to listOf("Aderezo ranch (adentro)"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (limón pimienta + 2 catsup)")
                )
            ),
            // 5. Adicionales y Bebidas (2 fichas)
            RecipeDish("kb_23", "Adicionales y Bebidas", "Adicionales del Menú (200 g c/u)",
                "Porción estándar de 200 g cada uno.", "Carta",
                groups = linkedMapOf(
                    IngredientGroup.GUARNICION to listOf("Puré de papa (200 g)", "Papas a la francesa (200 g + limón pimienta + 2 catsup)", "Papa gajo (200 g)", "Frijoles refritos (200 g)", "Ensalada simple (200 g)")
                )
            ),
            RecipeDish("kb_24", "Adicionales y Bebidas", "Bebidas (Barra de Vitrolero)",
                "Servir desde el vitrolero con hielo al momento del empaque para conservar frescura.", "Carta",
                groups = linkedMapOf(
                    IngredientGroup.GUARNICION to listOf("Agua de limón", "Agua de pepino", "Agua de Jamaica", "Agua de horchata", "Té helado")
                )
            )
        )
    )

    val pastaMia = BrandRecipeBook(
        brand = RecipeBrandId.PASTA_MIA,
        title = "Recetario Visual — Pasta Mía",
        subtitle = "Guía de armado, gramajes, salsas y empaque para los 18 platillos y fichas.",
        generalRules = listOf(
            "Control previo: verificar que la porción de pasta no desprenda olores desagradables; de ser así, mermar y anotar.",
            "Gramaje estándar: 250 g de pasta y 200 g de la salsa indicada. Todas las salsas llevan Knorr Suiza, finas hierbas y rectificar sal.",
            "Salsa Alfredo / Blanca Cremosa: 3/4 de media crema, Knorr Suiza, finas hierbas y 1 lámina de queso manchego.",
            "Proteínas: Todas llevan pollo (150 g crudo / 100 g cocido) excepto Boloñesa, Pasta Pizza, Fusilli a la Romana, Fusilli con Atún y Penne con Mini Albóndigas (8 pzas / 100 g). Todas llevan parmesano excepto Arma Tu Pasta.",
            "Empaque: Contenedor 17×14 transparente (o 7×7 liso si se agota), envuelto con Vitalfilm, tenedor y bolsa No. 20 de cartón."
        ),
        dishes = listOf(
            // 1. Pastas Clásicas y al Pesto (6)
            RecipeDish("pm_01", "Pastas Clásicas y al Pesto", "Pasta al Aglio e Olio",
                "Espagueti en aceite de oliva, abundante ajo, chile quebrado, perejil, cebolla sofrita y pollo.", "Ref. Pág. 2",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Espagueti (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Fajitas de pechuga de pollo (130 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso parmesano (topping)"),
                    IngredientGroup.VEGETALES to listOf("Abundante ajo", "Rajas de cebolla sofrita", "Chile quebrado", "Perejil"),
                    IngredientGroup.ADEREZO to listOf("Aceite de oliva (200 g)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_02", "Pastas Clásicas y al Pesto", "Spaghetti a la Boloñesa",
                "Spaghetti con salsa espesa de carne molida, verduras finas, vino y tomate. No lleva pollo.", "Ref. Pág. 3",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Spaghetti (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Carne molida en salsa boloñesa (sin pollo)"),
                    IngredientGroup.QUESO to listOf("Queso parmesano (topping)"),
                    IngredientGroup.VEGETALES to listOf("Verduras finamente picadas"),
                    IngredientGroup.ADEREZO to listOf("Salsa boloñesa con vino y tomate (200 g)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_03", "Pastas Clásicas y al Pesto", "Spaghetti Rojo a las Finas Hierbas",
                "Spaghetti rojo con salsa roja (200 g), fajitas de pollo a la plancha y parmesano.", "Ref. Pág. 11",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Spaghetti (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Fajitas de pollo a la plancha (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso parmesano (topping)"),
                    IngredientGroup.ADEREZO to listOf("Salsa roja (200 g)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_04", "Pastas Clásicas y al Pesto", "Spaghetti al Pesto",
                "Spaghetti con salsa pesto (200 g), pollo y topping de parmesano.", "Ref. Agregado",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Spaghetti (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Pollo (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso parmesano (topping)"),
                    IngredientGroup.ADEREZO to listOf("Salsa pesto (200 g)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_05", "Pastas Clásicas y al Pesto", "Penne al Pesto",
                "Pasta Penne con salsa pesto (200 g), pollo y parmesano.", "Ref. Agregado",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pasta Penne (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Pollo (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso parmesano (topping)"),
                    IngredientGroup.ADEREZO to listOf("Salsa pesto (200 g)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_06", "Pastas Clásicas y al Pesto", "Penne Rigate al Pesto Rosso",
                "Penne Rigate en salsa Pesto Rosso (90% pomodoro + 10% pesto), pollo y parmesano.", "Ref. Agregado",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Penne Rigate (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Pollo (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso parmesano (topping)"),
                    IngredientGroup.ADEREZO to listOf("Pesto Rosso (200 g: 90% pomodoro + 10% pesto)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            // 2. Pastas Cremosas y Especialidades (7)
            RecipeDish("pm_07", "Pastas Cremosas y Especialidades", "Pasta Esquite",
                "Fusilli con elote, queso crema, media crema, cebollín, perejil, chile quebrado y pollo.", "Ref. Pág. 1",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Fusilli (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Fajitas de pollo (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso crema", "Queso parmesano (topping)"),
                    IngredientGroup.VEGETALES to listOf("Mix de granos de elote", "Cebollín picado", "Perejil", "Chile quebrado"),
                    IngredientGroup.ADEREZO to listOf("Media crema (200 g)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_08", "Pastas Cremosas y Especialidades", "Pasta Pizza",
                "Penne con pomodoro, pepperoni, manchego, mozzarella y parmesano. No lleva pollo.", "Ref. Pág. 5",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pasta Penne (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Pepperoni (sin pollo)"),
                    IngredientGroup.QUESO to listOf("1 lámina queso manchego", "Queso mozzarella", "Queso parmesano (topping)"),
                    IngredientGroup.ADEREZO to listOf("Salsa pomodoro (200 g)", "Finas hierbas", "Knorr Suiza", "Rectificar sal")
                )
            ),
            RecipeDish("pm_09", "Pastas Cremosas y Especialidades", "Fusilli a la Romana",
                "Fusilli en salsa blanca cremosa con frutos secos, hongos salteados y lechuga. No lleva pollo.", "Ref. Pág. 6",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Fusilli (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Sin pollo"),
                    IngredientGroup.QUESO to listOf("1 lámina queso manchego (en salsa)", "Queso parmesano (topping)"),
                    IngredientGroup.VEGETALES to listOf("Frutos secos", "Hongos salteados", "Lechuga"),
                    IngredientGroup.ADEREZO to listOf("Salsa blanca cremosa (200 g: 3/4 media crema)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_10", "Pastas Cremosas y Especialidades", "Fusilli con Atún",
                "Fusilli en salsa blanca cremosa con hojuelas de atún y albahaca. No lleva pollo.", "Ref. Pág. 7",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Fusilli (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Hojuelas de atún (sin pollo)"),
                    IngredientGroup.QUESO to listOf("1 lámina queso manchego (en salsa)", "Queso parmesano (topping)"),
                    IngredientGroup.VEGETALES to listOf("Hojas de albahaca"),
                    IngredientGroup.ADEREZO to listOf("Salsa blanca cremosa (200 g: 3/4 media crema)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_11", "Pastas Cremosas y Especialidades", "Penne con Hongos",
                "Penne en salsa blanca cremosa con champiñones salteados, fajitas de pollo y parmesano.", "Ref. Pág. 8",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pasta Penne (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Fajitas de pollo (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("1 lámina queso manchego (en salsa)", "Queso parmesano (topping)"),
                    IngredientGroup.VEGETALES to listOf("Champiñones salteados en la salsa"),
                    IngredientGroup.ADEREZO to listOf("Salsa cremosa (200 g: 3/4 media crema)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_12", "Pastas Cremosas y Especialidades", "Penne con Mini Albóndigas",
                "Penne con 8 mini albóndigas (100 g total) y salsa Alfredo. No lleva pollo.", "Ref. Pág. 9",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pasta Penne (250 g)"),
                    IngredientGroup.PROTEINA to listOf("8 mini albóndigas (100 g total; sin pollo)"),
                    IngredientGroup.QUESO to listOf("1 lámina queso manchego (en salsa)", "Queso parmesano (topping)"),
                    IngredientGroup.ADEREZO to listOf("Salsa Alfredo (200 g: 3/4 media crema)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_13", "Pastas Cremosas y Especialidades", "Spaghetti Blanco Cremoso",
                "Spaghetti en salsa blanca cremosa con fajitas de pollo y parmesano.", "Ref. Pág. 12",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Spaghetti (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Fajitas de pollo (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("1 lámina queso manchego (en salsa)", "Queso parmesano (topping)"),
                    IngredientGroup.ADEREZO to listOf("Salsa blanca cremosa (200 g: 3/4 media crema)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            // 3. Ensaladas de Pasta (2)
            RecipeDish("pm_14", "Ensaladas de Pasta", "Ensalada de Caracol",
                "Pasta codito al dente con tomate cherry, albahaca, panela, pollo y parmesano.", "Ref. Pág. 4",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pasta codito al dente (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Fajitas de pollo a la plancha (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso panela", "Queso parmesano (topping)"),
                    IngredientGroup.VEGETALES to listOf("Tomate cherry", "Albahaca"),
                    IngredientGroup.ADEREZO to listOf("Finas hierbas", "Knorr Suiza", "Rectificar sal")
                )
            ),
            RecipeDish("pm_15", "Ensaladas de Pasta", "Ensalada Italiana",
                "Penne a las finas hierbas con frutos secos, hongos salteados, lechuga, panela, aderezo italiano y pollo.", "Ref. Pág. 10",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Penne a las finas hierbas (250 g)"),
                    IngredientGroup.PROTEINA to listOf("Pollo (150 g crudo / 100 g cocido)"),
                    IngredientGroup.QUESO to listOf("Queso panela en cubos", "Queso parmesano (topping)"),
                    IngredientGroup.VEGETALES to listOf("Frutos secos", "Hongos salteados", "Lechuga"),
                    IngredientGroup.ADEREZO to listOf("Aderezo italiano (200 g)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            // 4. Arma Tu Pasta y Proteínas Extra (3)
            RecipeDish("pm_16", "Arma Tu Pasta y Proteínas Extra", "Arma Tu Pasta",
                "Única pasta que se arma según comanda de DiDi (250 g pasta + 200 g salsa).", "Ref. Pág. 15",
                callout = "Atención comanda DiDi: colocar ÚNICAMENTE lo que indique el cliente (no lleva parmesano ni extras si no se solicitan).",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Espagueti, Penne Rigate o Fusilli (250 g según comanda)"),
                    IngredientGroup.PROTEINA to listOf("Según comanda: Pollo/Arrachera (130 g crudo / 100 g cocido) o Salmón (100 g cocido)"),
                    IngredientGroup.ADEREZO to listOf("Salsa elegida (200 g)", "Knorr Suiza", "Finas hierbas", "Rectificar sal")
                )
            ),
            RecipeDish("pm_17", "Arma Tu Pasta y Proteínas Extra", "Fajitas de Pollo (Pechuga)",
                "Porción extra de fajitas de pechuga de pollo.", "Ref. Pág. 14",
                groups = linkedMapOf(IngredientGroup.PROTEINA to listOf("Fajitas de pechuga de pollo (130 g crudo / 100 g cocido)"))
            ),
            RecipeDish("pm_18", "Arma Tu Pasta y Proteínas Extra", "Arrachera (Fajitas) / Salmón",
                "Porción extra de fajitas de arrachera o salmón.", "Ref. Pág. 13",
                groups = linkedMapOf(IngredientGroup.PROTEINA to listOf("Fajitas de arrachera (130 g crudo / 100 g cocido)", "Opcional Salmón (100 g cocido completo)"))
            )
        )
    )

    val wingsBox = BrandRecipeBook(
        brand = RecipeBrandId.WINGS_BOX,
        title = "Recetario Visual — Wings Box",
        subtitle = "Tiempos de cocción, pesaje final y salsas para los 23 platillos y recetas base.",
        generalRules = listOf(
            "Pesaje final obligatorio: Todos los productos entregados van pesados en peso final (ej. 1 kg de 4 sabores = 4 grupos en aluminio de 250 g con salsa).",
            "Verificación interna crítica: Los boneless no deben quedar crudos en el centro y las alitas deben ir bien cocidas.",
            "Tiempos de cocción: Alitas 9 min pre-freído + 5–7 min freído. Boneless 6–7 min pre-freído + 2–3 min freído.",
            "Guarnición estándar: 6 bastones de vegetales, 1 oz de Ranch y 2 sobres de catsup. Papas: ind./½ kg = 200 g cruda / 150 g frita; ¾ y 1 kg = 400 g cruda / 300 g frita.",
            "Wings Burguer's: NO llevan vegetales ni jamón y el pan va dorado por ambos lados."
        ),
        extraBannerTitle = "13 Sabores Disponibles (Alitas y Boneless)",
        extraBannerText = "BBQ, Tamarindo, Limón Pimienta, Cheddar Jalapeño, Xtremo, Teriyaki, Naranja Chipotle, Crema y Especias, Piña Hot, Mango Habanero, Buffalo, Ajo Parmesano, Miel Chipotle.",
        dishes = listOf(
            // 1. Alitas (7)
            RecipeDish("wb_01", "Alitas", "Alitas Individuales (6 Piezas)",
                "6 alitas doradas y bien cocidas, salseadas, con papas, vegetales, Ranch y catsup.", "Ref. Pág. 11",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("6 alitas (9 min pre-freído + 5–7 min freído)"),
                    IngredientGroup.ADEREZO to listOf("Salsa a elegir (13 sabores)", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (200 g cruda / 150 g frita + limón pimienta)", "Pesar producto final")
                )
            ),
            RecipeDish("wb_02", "Alitas", "1/2 Kilo de Alitas + 150 g Papas",
                "Aprox. 14–17 piezas, peso final con salsa.", "Ref. Pág. 11",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("1/2 kg de alitas (peso final con salsa)"),
                    IngredientGroup.ADEREZO to listOf("Salsa(s) a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (200 g cruda / 150 g frita + limón pimienta)", "Separar sabores en aluminio pesando c/u")
                )
            ),
            RecipeDish("wb_03", "Alitas", "3/4 Kilo de Alitas + 300 g Papas",
                "Aprox. 21–25 piezas, peso final con salsa.", "Ref. Pág. 11",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("3/4 kg de alitas (peso final con salsa)"),
                    IngredientGroup.ADEREZO to listOf("Salsa(s) a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (400 g cruda / 300 g frita + limón pimienta)", "Separar sabores en aluminio pesando c/u")
                )
            ),
            RecipeDish("wb_04", "Alitas", "1 Kilo de Alitas + 300 g Papas",
                "Aprox. 26–32 piezas, hasta 4 sabores (ej. 4×250 g en aluminio).", "Ref. Pág. 8",
                callout = "Si elige 4 sabores, pesar 4 grupos iguales de 250 g con salsa separados en aluminio.",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("1 kg de alitas (peso final con salsa)"),
                    IngredientGroup.ADEREZO to listOf("Hasta 4 sabores a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (400 g cruda / 300 g frita + limón pimienta)", "Separar por aluminio (ej. 4×250 g)")
                )
            ),
            RecipeDish("wb_05", "Alitas", "1 Kilo de Alitas + 300 g Papas + Coca 2 L",
                "Combo para 3–4 personas con Coca-Cola 2 L.", "Ref. Pág. 8",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("1 kg de alitas (peso final con salsa)"),
                    IngredientGroup.ADEREZO to listOf("Salsa(s) a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (400 g cruda / 300 g frita)", "Coca-Cola 2 L", "Separar sabores en aluminio por peso")
                )
            ),
            RecipeDish("wb_06", "Alitas", "Alitas para Toda la Familia (30 Alitas)",
                "Combo para 3–4 personas con 30 alitas en 1 salsa a elegir.", "Ref. Pág. 8",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("30 alitas (cocción completa)"),
                    IngredientGroup.ADEREZO to listOf("1 salsa a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Verificar dorado homogéneo y peso final")
                )
            ),
            RecipeDish("wb_07", "Alitas", "Super Combo 40 Alitas",
                "Combo para 5–8 personas con hasta 2 salsas separadas en aluminio.", "Ref. Pág. 8",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("40 alitas (cocción completa)"),
                    IngredientGroup.ADEREZO to listOf("Hasta 2 salsas a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Separar los 2 sabores con aluminio")
                )
            ),
            // 2. Boneless (5)
            RecipeDish("wb_08", "Boneless", "Boneless Individuales (6 Piezas)",
                "6 boneless crujientes (6–7 min pre-freído + 2–3 min freído).", "Ref. Pág. 10",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("6 boneless (verificar que no estén crudos al centro)"),
                    IngredientGroup.ADEREZO to listOf("Salsa a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (200 g cruda / 150 g frita + limón pimienta)")
                )
            ),
            RecipeDish("wb_09", "Boneless", "1/2 Kilo de Boneless + 150 g Papas",
                "Aprox. 13–15 piezas, peso final con salsa.", "Ref. Pág. 10",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("1/2 kg de boneless (peso final con salsa)"),
                    IngredientGroup.ADEREZO to listOf("Salsa(s) a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (200 g cruda / 150 g frita)", "Separar sabores en aluminio pesando c/u")
                )
            ),
            RecipeDish("wb_10", "Boneless", "3/4 Kilo de Boneless + 300 g Papas",
                "Aprox. 18–22 piezas, peso final con salsa.", "Ref. Pág. 10",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("3/4 kg de boneless (peso final con salsa)"),
                    IngredientGroup.ADEREZO to listOf("Salsa(s) a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (400 g cruda / 300 g frita)", "Separar sabores en aluminio pesando c/u")
                )
            ),
            RecipeDish("wb_11", "Boneless", "1 Kilo de Boneless + 300 g Papas",
                "Aprox. 24–32 piezas, peso final con salsa.", "Ref. Pág. 9",
                callout = "Si elige varios sabores, pesar grupos iguales separados en aluminio con salsa para completar 1 kg final.",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("1 kg de boneless (peso final con salsa)"),
                    IngredientGroup.ADEREZO to listOf("Salsa(s) a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (400 g cruda / 300 g frita)", "Separar sabores en aluminio por peso final")
                )
            ),
            RecipeDish("wb_12", "Boneless", "1 Kilo de Boneless + 300 g Papas + Coca 2 L",
                "Combo para 3–4 personas con Coca-Cola 2 L.", "Ref. Pág. 9",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("1 kg de boneless (peso final con salsa)"),
                    IngredientGroup.ADEREZO to listOf("Salsa(s) a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.GUARNICION to listOf("Papas a la francesa (400 g cruda / 300 g frita)", "Coca-Cola 2 L", "Separar sabores en aluminio por peso")
                )
            ),
            // 3. Samplers (3)
            RecipeDish("wb_13", "Samplers", "Sampler 1",
                "4 alitas, 2 dedos de queso, 100 g papas, 6 bastones, Ranch y 2 catsup.", "Ref. Pág. 2",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("4 alitas (cocción completa)"),
                    IngredientGroup.QUESO to listOf("2 dedos de queso"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.ADEREZO to listOf("Salsa de alitas a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.GUARNICION to listOf("100 g papas a la francesa (limón pimienta)")
                )
            ),
            RecipeDish("wb_14", "Samplers", "Sampler 2",
                "5 boneless, 3 aros de cebolla, 100 g papas, 6 bastones, Ranch y 2 catsup.", "Ref. Pág. 2",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("5 boneless (cocción completa)"),
                    IngredientGroup.BASE to listOf("3 aros de cebolla"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.ADEREZO to listOf("Salsa de boneless a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.GUARNICION to listOf("100 g papas a la francesa (limón pimienta)")
                )
            ),
            RecipeDish("wb_15", "Samplers", "Sampler 3",
                "4 alitas, 3 aros de cebolla, 2 dedos de queso, 100 g papas, 6 bastones, Ranch y 2 catsup.", "Ref. Pág. 4",
                groups = linkedMapOf(
                    IngredientGroup.PROTEINA to listOf("4 alitas (cocción completa)"),
                    IngredientGroup.QUESO to listOf("2 dedos de queso"),
                    IngredientGroup.BASE to listOf("3 aros de cebolla"),
                    IngredientGroup.VEGETALES to listOf("6 bastones de vegetales"),
                    IngredientGroup.ADEREZO to listOf("Salsa de alitas a elegir", "1 oz Ranch", "2 sobres catsup"),
                    IngredientGroup.GUARNICION to listOf("100 g papas a la francesa (limón pimienta)")
                )
            ),
            // 4. Wings Burguer's (3)
            RecipeDish("wb_16", "Wings Burguer's", "Classic Burguer",
                "Pan Súper Bimbollo dorado ambos lados, res, cheddar, tocino, aderezo especial y cebolla caramelizada.", "Ref. Pág. 7",
                callout = "Importante: NO lleva vegetales ni jamón. El pan debe ir dorado por ambos lados.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Súper Bimbollo (dorado por ambos lados)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res", "Tocino (sin jamón)"),
                    IngredientGroup.QUESO to listOf("Queso cheddar"),
                    IngredientGroup.VEGETALES to listOf("Cebolla caramelizada (sin vegetales frescos)"),
                    IngredientGroup.ADEREZO to listOf("Aderezo especial")
                )
            ),
            RecipeDish("wb_17", "Wings Burguer's", "Cheese Burguer",
                "Pan Súper Bimbollo dorado ambos lados, res, abundante cheddar, tocino, cebolla caramelizada y aderezo.", "Ref. Pág. 5",
                callout = "Importante: NO lleva vegetales ni jamón. El pan debe ir dorado por ambos lados.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Súper Bimbollo (dorado por ambos lados)"),
                    IngredientGroup.PROTEINA to listOf("Carne de res", "Tocino (sin jamón)"),
                    IngredientGroup.QUESO to listOf("Abundante queso cheddar"),
                    IngredientGroup.VEGETALES to listOf("Cebolla caramelizada (sin vegetales frescos)"),
                    IngredientGroup.ADEREZO to listOf("Aderezo especial")
                )
            ),
            RecipeDish("wb_18", "Wings Burguer's", "Big Burguer",
                "Pan Súper Bimbollo dorado ambos lados, doble carne de res, cheddar, tocino y aderezo especial.", "Ref. Pág. 6",
                callout = "Importante: NO lleva vegetales ni jamón. El pan debe ir dorado por ambos lados.",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Pan Súper Bimbollo (dorado por ambos lados)"),
                    IngredientGroup.PROTEINA to listOf("Doble carne de res", "Tocino (sin jamón)"),
                    IngredientGroup.QUESO to listOf("Queso cheddar"),
                    IngredientGroup.VEGETALES to listOf("Sin vegetales frescos"),
                    IngredientGroup.ADEREZO to listOf("Aderezo especial")
                )
            ),
            // 5. Snacks (5)
            RecipeDish("wb_19", "Snacks", "Papa a la Francesa",
                "200 g cruda / 150 g frita con limón pimienta, cátsup y aderezo.", "Ref. Pág. 3",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Papas a la francesa (200 g cruda / 150 g frita)"),
                    IngredientGroup.ADEREZO to listOf("Toque limón pimienta", "2 sobres cátsup", "Aderezo / queso")
                )
            ),
            RecipeDish("wb_20", "Snacks", "Papas Gajo",
                "200 g cruda / 150 g frita con aderezo y 2 sobres cátsup.", "Ref. Pág. 3",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Papas gajo (200 g cruda / 150 g frita)"),
                    IngredientGroup.ADEREZO to listOf("Aderezo de elección", "2 sobres cátsup")
                )
            ),
            RecipeDish("wb_21", "Snacks", "Papa Crisscut",
                "200 g cruda / 150 g frita con aderezo y 2 sobres cátsup.", "Ref. Pág. 3",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Papas crisscut (200 g cruda / 150 g frita)"),
                    IngredientGroup.ADEREZO to listOf("Aderezo de elección", "2 sobres cátsup")
                )
            ),
            RecipeDish("wb_22", "Snacks", "Aros de Cebolla",
                "Aros de cebolla dorados y crujientes con aderezo y cátsup.", "Ref. Pág. 3",
                groups = linkedMapOf(
                    IngredientGroup.BASE to listOf("Aros de cebolla crujientes"),
                    IngredientGroup.ADEREZO to listOf("Aderezo de elección", "Salsa cátsup")
                )
            ),
            RecipeDish("wb_23", "Snacks", "Dedos de Queso (5 Piezas)",
                "5 piezas de dedos de queso crujientes con cheddar y cátsup.", "Ref. Pág. 1",
                groups = linkedMapOf(
                    IngredientGroup.QUESO to listOf("5 piezas dedos de queso", "Queso cheddar (acompañamiento)"),
                    IngredientGroup.ADEREZO to listOf("Salsa cátsup")
                )
            ),
            // 6. Salsas Base de la Casa (2)
            RecipeDish("wb_24", "Salsas de la Casa", "Salsa Ajo Parmesano",
                "Licuar 3 medias cremas, 100 g ajo, Knorr Suiza, pimienta, sal y 50 g parmesano; mezclar al final 50 g ajo picado y refrigerar.", "Prep. Cocina",
                groups = linkedMapOf(
                    IngredientGroup.ADEREZO to listOf("3 medias cremas", "100 g ajo (para licuar)", "Knorr Suiza", "Pimienta y sal", "50 g queso parmesano", "50 g ajo picado (agregado al final)")
                )
            ),
            RecipeDish("wb_25", "Salsas de la Casa", "Salsa Crema y Especias",
                "Licuar todos los ingredientes hasta obtener una pasta homogénea y refrigerar.", "Prep. Cocina",
                groups = linkedMapOf(
                    IngredientGroup.ADEREZO to listOf("3 medias cremas", "1/2 sobre de finas hierbas", "Knorr Suiza", "Pimienta y sal", "50 g queso parmesano")
                )
            )
        )
    )
}
