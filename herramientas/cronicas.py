# -*- coding: utf-8 -*-
"""
Las crónicas de los jefes: libros escritos que salen en los cofres de las ruinas y criptas.

Cada jefe tiene 4 volúmenes: cuentan una historia y, metidas en ella, las pistas de cómo invocarlo (ninguno basta
por sí solo). Uno de ellos, al azar, sale SIEMPRE en el cofre del tesoro del fondo de la cripta.

Uso:  python herramientas/cronicas.py
Reescribe el grupo "cronica" de las tablas de botín:
    data/yonga/loot_tables/chests/tesoro_<jefe>_<1..4>.json

Cada página cabe en un libro de Minecraft si no pasa de ~230 caracteres (el script avisa si alguna se pasa).
"""
import json
import os

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'forge-1.20.1-47.4.10-mdk', 'src', 'main',
                    'resources', 'data', 'yonga', 'loot_tables', 'chests')
MAX_PAGINA = 230

CRONICAS = {
    # ------------------------------------------------------------------------------------------------------------
    # EL PEZ DEL VIENTO
    #   Ritual: plataforma de 3x3 de cuarzo (cualquiera), una vara del End de pie en cada esquina, los cuatro
    #   lados vacíos y, por último, un pararrayos en el centro. Mundo con cielo, sitio abierto y nada encima.
    #   I   -> dónde: un cielo abierto, sin montes, árboles altos ni techo; nunca en el Nether ni en el End.
    #   II  -> la base: nueve piedras blancas del mundo del fuego (cuarzo), tres por tres; el altar se consume.
    #   III -> las esquinas: cuatro varas de luz del Fin, en pie; los lados, vacíos.
    #   IV  -> el último gesto: la punta de cobre que llama al rayo, en el centro.
    # ------------------------------------------------------------------------------------------------------------
    'pez': {
        'autor': 'Cronista del Llano',
        'volumenes': [
            ('Crónicas del Viento, I', [
                "CRÓNICAS DEL VIENTO\n\nVolumen primero:\nLa pastora del llano",
                "Esta es la historia de Ileana de los Altos, tal como me la contó ella misma, ya vieja, junto al "
                "fuego. Yo solo la pongo por escrito para que no se la lleve el viento.",
                "Ileana guardaba cabras en el Llano de las Cumbres, una meseta tan rasa que desde ella se veía la "
                "curva del mundo. No crecía allí ni un árbol: solo hierba corta y piedras.",
                "Cada primavera, el Pez del Viento bajaba a aquel llano. Ileana lo vio por primera vez con siete "
                "años: un cachalote blanco, con alas de pluma y un halo de oro, nadando por el aire.",
                "Su abuelo le explicó por qué venía allí y no a otro sitio: «Es muy grande, niña. En los valles se "
                "le enredan las alas en los riscos, y en el bosque le arañan la tripa los árboles. Aquí nada le "
                "estorba».",
                "—¿Y nunca baja dentro de las casas? —preguntó ella.\nEl abuelo se rio tanto que se le cayó la "
                "pipa.\n—El Pez no entra donde hay techo. Necesita el cielo entero encima.",
                "Aquel verano pasó por el llano un mercader de piel tiznada que venía del mundo de fuego que hay "
                "debajo del nuestro. Al ver al Pez lloró como un niño: allá abajo el cielo es de piedra, y nunca "
                "lo habían visto.",
                "Tampoco lo vieron jamás los que viven más allá del vacío, en la tierra del Fin. Allí no hay cielo "
                "por el que nadar. Ileana creció pensando que el Pez era un regalo solo para su mundo.",
                "Luego llegó la guerra. Los regentes juraron lealtad al Anverso de Dios y el cielo se rasgó como "
                "una tela vieja. Esa primavera el Pez no bajó al llano: pasó muy alto, bramando, sin mirar a "
                "nadie.",
                "Ileana lo estuvo esperando muchas noches. No volvió. Fue entonces cuando juró que algún día lo "
                "haría bajar ella misma.\n\n(Continúa en el volumen segundo).",
            ]),
            ('Crónicas del Viento, II', [
                "CRÓNICAS DEL VIENTO\n\nVolumen segundo:\nEl cantero",
                "Bertrán el cantero conoció a Ileana cuando ella tenía veinte años y él cuarenta. Fue ella quien lo "
                "buscó: le habían dicho que nadie en las montañas entendía la piedra como él.",
                "—Quiero levantarle un altar al Pez —le dijo—. Uno como los de antes.\nBertrán conocía los altares "
                "de antes. Quedaban pocos, y todos rotos, pero había tocado sus losas: eran blancas, lechosas, de "
                "veta fina.",
                "—Esa piedra no es de aquí —le explicó—. Crece en cristales entre la roca roja del mundo de fuego. "
                "Para conseguirla hay que bajar.\nIleana no dudó ni un momento.\n—Pues bajaremos.",
                "Bertrán pasó tres semanas allá abajo, arrancando cristales con el pico mientras el calor le "
                "quemaba las cejas. Volvió con los sacos llenos y una tos que no se le quitó en años.",
                "En su taller trabajó la piedra a su manera: unas losas pulidas, otras labradas, una en forma de "
                "columna, otras como ladrillos. «Al Pez le da igual la talla», decía. «Lo que reconoce es la "
                "piedra».",
                "Las llevaron al Llano de las Cumbres, y él las asentó con cuidado: nueve losas, tres por tres, "
                "lisas como una mesa. Ileana quiso saber si con aquello bastaba.",
                "—No sé lo que va encima, muchacha. Yo hago suelos, no oraciones. Pero los altares viejos tienen "
                "marcas de fuego, y nunca he visto uno entero. Lo que se le ofrece al Pez no vuelve.\n\n(Continúa "
                "en el volumen tercero).",
            ]),
            ('Crónicas del Viento, III', [
                "CRÓNICAS DEL VIENTO\n\nVolumen tercero:\nLas estrellas del lomo",
                "Ileana pasó aquel invierno mirando el altar vacío. Una noche despejada, tumbada sobre las losas, "
                "contó las estrellas que recordaba en el lomo del Pez. Eran muchas, pero cuatro brillaban más que "
                "el resto.",
                "Formaban un cuadrado perfecto en su espalda, una en cada esquina. «Si quiere reconocer su sitio», "
                "pensó, «tiene que ver desde arriba el mismo dibujo que lleva puesto».",
                "Las antorchas no servían: se apagaban con el viento del llano. Las estrellas del Pez no se apagan "
                "nunca. Hacía falta una luz que no ardiera.",
                "Esa luz solo existe en la tierra del Fin, más allá del vacío: varas blancas que brillan sin llama "
                "en las torres de las ciudades que flotan. Ileana fue a buscarlas con dos compañeros. Solo uno "
                "volvió con ella.",
                "Trajo cuatro varas. Las clavó de pie sobre las losas de las esquinas, mirando al cielo, igual que "
                "las estrellas miran hacia fuera desde la espalda del Pez.",
                "Su compañero, Odo, quiso poner una quinta en medio y faroles en los lados, para que se viera "
                "mejor. Ileana lo detuvo:\n—Los lados se quedan vacíos. Y el centro no es para una luz.",
                "—¿Para qué es, entonces?\n—Para lo último —respondió ella—. Para lo que lo despierte todo.\nPero "
                "aún no sabía qué era.\n\n(Continúa en el volumen cuarto).",
            ]),
            ('Crónicas del Viento, IV', [
                "CRÓNICAS DEL VIENTO\n\nVolumen cuarto:\nLa tormenta",
                "La respuesta se la dio el herrero de la aldea, un viejo medio sordo que había conocido a su "
                "abuelo:\n—Tu abuelo siempre decía que el Pez traía la tormenta. Que antes de verlo, caía un rayo.",
                "Ileana lo recordó entonces: un trueno en un día sin nubes y, al levantar la vista, el Pez bajando "
                "entre la luz. No era que el Pez trajera el rayo. Era el rayo el que lo traía a él.",
                "El herrero subió al tejado de la fragua y arrancó la punta de cobre que llevaba años atrayendo "
                "las tormentas lejos de las casas.\n—Llévatela. A mí ya no me hace falta.",
                "Ileana subió sola al llano. Con la luz de las cuatro varas a su alrededor, alzó la punta de cobre "
                "en el centro del altar. Fue lo último que puso.",
                "El altar estalló en luz. Cayó un rayo del cielo limpio, y la piedra y las varas se hicieron "
                "polvo. Muy arriba, una sombra blanca empezó a bajar en espiral, cantando por primera vez en años.",
                "Pero no la reconoció, y se lanzó contra ella desde el cielo. Ileana vio que, tras dejarse caer de "
                "cabeza contra el suelo, el Pez se quedaba tendido y aturdido, y que ese era el momento de "
                "herirlo.",
                "Cuando por fin le hizo sangre, el Pez se partió en dos y, más tarde, en cuatro. Todos nadaban "
                "igual, pero solo uno era de carne: los demás se deshacían al primer golpe, como reflejos en el "
                "agua.",
                "No sé cómo terminó aquella pelea. Ileana nunca quiso contármelo. Solo me dijo que, cuando todo "
                "acabó, el viento del llano volvió a saber adónde ir.\n\n— Fin de las Crónicas del Viento.",
            ]),
        ],
    },
    'zor': {
        'autor': 'Tobías, aprendiz de herrero',
        'volumenes': [
            ('Crónicas de la Brasa, I', [
                "CRÓNICAS DE LA BRASA\n\nVolumen primero:\nEl fuego del hogar",
                "Me llamo Tobías, y fui aprendiz en la fragua de los Ferrán, en las mesetas rojas. Esta es la "
                "historia de Maren Ferrán, la hija del herrero, y del dragón que le quemó la casa.",
                "Antes de la guerra, Zor no era el Quemado. Era el fuego que dormía bajo las mesetas. Los viejos "
                "decían que, si las fraguas nunca se enfriaban, era porque él se enroscaba bajo la tierra para "
                "darles calor.",
                "Una vez al año salía. La tierra temblaba, se abría un agujero humeante y Zor subía en columna, "
                "largo como un río, con escamas de brasa. Luego daba vueltas en el cielo antes de volver a hundirse.",
                "Por eso las aldeas tenían en lo alto una explanada sin casas ni árboles. «Zor necesita sitio para "
                "dar sus vueltas», decía el padre de Maren. «En un barranco se ahogaría, y bajo un techo no saldría "
                "jamás».",
                "Hubo un forastero del mundo de fuego que se rio de aquello. «Allí abajo no hace falta llamar a "
                "nadie», dijo. «No hay cielo por el que volar». Esa noche se fue sin ver a Zor, y nunca entendió lo "
                "que se perdía.",
                "Entonces llegó la guerra. Cuando los regentes juraron lealtad al Anverso de Dios, Zor juró con "
                "ellos. Dicen que el Anverso le dio un fuego nuevo, más fuerte, pero que ese fuego lo quemó por "
                "dentro.",
                "Desde entonces su llama es azul y fría. Aquel año salió de la tierra en mitad de la aldea, sin "
                "avisar, y se llevó por delante la casa de los Ferrán. El hermano pequeño de Maren estaba dentro.",
                "Maren tenía dieciséis años. Esa noche no lloró. Se sentó delante de las cenizas y dijo que haría "
                "salir a Zor de la tierra, y que esta vez sería ella la que eligiera dónde.\n\n(Continúa en el "
                "volumen segundo).",
            ]),
            ('Crónicas de la Brasa, II', [
                "CRÓNICAS DE LA BRASA\n\nVolumen segundo:\nLa piedra negra",
                "La vieja Tula había visto salir a Zor muchas veces, cuando aún era el fuego del hogar. Maren fue a "
                "verla con una pregunta: ¿sobre qué se le llamaba?",
                "—Sobre lo que él conoce —dijo Tula—. Zor nació en el mundo de fuego, y allí la piedra es negra "
                "como el carbón apagado. Los cerdos de oro levantan sus fortalezas con ella. Si la pisa, se siente "
                "en casa.",
                "Maren cruzó el portal con un saco de oro, porque Tula le había advertido que aquellos cerdos no dan "
                "nada gratis. Pasó un mes allí abajo, entre ríos de lava, cambiando oro por piedra.",
                "Volvió con bloques de todas clases: en bruto, pulida, en ladrillos, labrada. Uno tenía vetas de oro "
                "y se lo quiso dar a Tula, pero la vieja se rio. «Ponlo también. A Zor siempre le gustó el oro».",
                "En lo alto de la meseta, en la explanada de siempre, Maren asentó nueve bloques: tres por tres, "
                "bien nivelados. Yo le ayudé a subirlos. Pesaban como muertos.",
                "—¿Y ya está? —le pregunté.\n—No —dijo ella—. Esto es solo donde va a pisar. Y Tula dice que de "
                "aquí no quedará nada: Zor se come lo que se le ofrece.\n\n(Continúa en el volumen tercero).",
            ]),
            ('Crónicas de la Brasa, III', [
                "CRÓNICAS DE LA BRASA\n\nVolumen tercero:\nLos que lloran en azul",
                "En las mesetas, a los muertos que se llevó Zor no se les reza: se les enciende un farol. Pero no "
                "uno cualquiera: un farol de fuego azul, el fuego frío que arde sobre la arena de las almas.",
                "Ese azul es el de la llama del Quemado. La gente dice que así los muertos no se pierden, porque "
                "siguen la luz que los mató hasta encontrar a quien los dejó a oscuras.",
                "El cementerio de la aldea estaba lleno de esos faroles. Maren pasó una tarde entera allí y, al "
                "anochecer, volvió con cuatro. Uno era el de su hermano.",
                "—¿Por qué cuatro? —le pregunté.\n—Porque Zor se lleva las cosas por las esquinas. Mira cómo dejó "
                "mi casa: cuatro esquinas quemadas y el resto en pie, de pura casualidad.",
                "Colgó los cuatro faroles en las esquinas de la piedra negra, uno en cada una. Yo quise poner algo "
                "en los lados, aunque fuera una antorcha para ver mejor, y Tula me apartó la mano de un manotazo.",
                "—Los lados se quedan vacíos, muchacho. Las almas no se tocan entre ellas. Y el centro tampoco es "
                "tuyo: el centro es para quien lo despierte.\n\n(Continúa en el volumen cuarto).",
            ]),
            ('Crónicas de la Brasa, IV', [
                "CRÓNICAS DE LA BRASA\n\nVolumen cuarto:\nLa calavera",
                "Tula contó lo último en voz baja. Cuando Zor juró lealtad al Anverso, hubo quienes juraron con él: "
                "guerreros de hueso y llama que lo seguían a todas partes.",
                "—El fuego nuevo los quemó también a ellos —dijo—. Se quedaron negros, y ahora vagan por las "
                "fortalezas del mundo de abajo con sus espadas de piedra. Son lo único que Zor todavía reconoce.",
                "Maren bajó otra vez. Tardó semanas en volver, y traía una mano vendada y una calavera negra, de "
                "esas que se les caen a los esqueletos oscuros muy de vez en cuando.",
                "Subimos a la meseta al amanecer. Con los cuatro faroles encendidos sobre la piedra negra, Maren "
                "dejó la calavera en el centro. Fue lo último que puso.",
                "La tierra tembló. La piedra, los faroles y la calavera se hundieron entre llamas azules y, bajo "
                "nuestros pies, algo larguísimo empezó a subir.",
                "Zor salió en columna y dio vueltas sobre nosotros. Luego se hundió en la tierra, y el polvo salió "
                "justo donde estábamos. Maren me empujó a un lado. Un instante después, Zor salió por allí mismo.",
                "Ya herido, se volvió más astuto: el polvo se paraba, como si fuera a salir, y luego se movía otra "
                "vez. Escupía bolas de fuego, y Maren le devolvió una de un espadazo. Le hizo más daño que "
                "cualquier tajo.",
                "En una de sus pasadas, Zor me atrapó entre los dientes y me subió al cielo. Si estoy vivo es "
                "porque Maren le golpeó hasta que me soltó, y caí muy cerca de ella.",
                "No diré cómo acabó. Solo que, desde aquel día, en la fragua de los Ferrán vuelve a hacer calor."
                "\n\n— Fin de las Crónicas de la Brasa.",
            ]),
        ],
    },
    'rey': {
        'autor': 'Edda de las Caravanas',
        'volumenes': [
            ('Crónicas de la Arena, I', [
                "CRÓNICAS DE LA ARENA\n\nVolumen primero:\nEl rey que dijo no",
                "Yo, Edda, nací en una caravana y crecí entre dunas. Lo que escribo aquí me lo enseñó el viejo "
                "Ezequiel, que fue maestro de caravanas durante cuarenta años y nunca perdió un camello.",
                "Antes de la guerra, el desierto tenía rey. No era un hombre: era un gigante de arenisca, alto como "
                "once casas puestas una encima de otra, con una calabaza por cabeza y una corona de oro.",
                "El Rey de Arenisca guardaba los caminos de las dunas. Para que le ayudaran, talló de su propia "
                "piedra a los centinelas: gigantes más pequeños, a su imagen, con la misma calabaza encendida por "
                "cabeza.",
                "Cuando los regentes juraron lealtad al Anverso de Dios, el Rey se negó. Dicen que fue el único de "
                "los grandes que dijo que no. Para castigarlo, el Anverso partió el tiempo bajo sus pies y lo "
                "enterró en la arena.",
                "Sus centinelas se quedaron quietos donde estaban, esperando una orden que nunca llegó. Hoy parecen "
                "estatuas medio enterradas, pero, si te acercas demasiado, se despiertan. No saben que su rey ya no "
                "manda.",
                "—¿Y si lo despertamos? —le pregunté a Ezequiel.\n—Despertarlo no es lo difícil. Lo difícil es tener "
                "sitio. Cuando se pone en pie, el Rey ocupa medio cielo.",
                "Me explicó que hace falta un llano enorme, de muchos pasos en todas direcciones: ni montes ni "
                "barrancos. Los palmerales dan igual, porque los aplasta al andar. Y encima, nada: solo cielo, y "
                "mucho.",
                "—¿Y en otros mundos? ¿En el del fuego?\n—Allí el cielo es de piedra, niña. El Rey se daría con la "
                "corona en el techo.\n\n(Continúa en el volumen segundo).",
            ]),
            ('Crónicas de la Arena, II', [
                "CRÓNICAS DE LA ARENA\n\nVolumen segundo:\nEl suelo del rey",
                "Ezequiel guardaba un mapa viejo con una cruz en mitad de un llano. Allí, decía, se reunían los "
                "antiguos para hablar con el Rey, antes de que se lo tragara la arena.",
                "Cuando llegamos, solo quedaba un cuadrado de nueve losas medio enterradas, tres por tres. Eran de "
                "arenisca: la arena del desierto, apretada por los siglos hasta volverse piedra.",
                "No eran todas iguales. Unas eran amarillas y otras rojas, como la arena de las mesetas. Unas tenían "
                "dibujos labrados, otras estaban cortadas en bloques y otras eran lisas como el agua quieta.",
                "—Al Rey le da igual el color o la talla —dijo Ezequiel—. Él está hecho de esa piedra. Le sirve "
                "cualquier arenisca, porque cualquier arenisca es un trozo de él.",
                "Limpiamos las losas, cambiamos las rotas por otras nuevas y las dejamos bien niveladas. Lino, el "
                "mozo de los camellos, preguntó si podía llevarse una de recuerdo.",
                "—Llévatela ahora o nunca —le contestó el viejo—. Cuando el Rey se levante, no quedará ni el polvo. "
                "El suelo que se le ofrece se lo queda él.\n\n(Continúa en el volumen tercero).",
            ]),
            ('Crónicas de la Arena, III', [
                "CRÓNICAS DE LA ARENA\n\nVolumen tercero:\nEl tributo",
                "En tiempos del Rey, las caravanas pagaban tributo para cruzar sus dunas. No pagaban con monedas, "
                "porque el Rey no sabía qué hacer con ellas. Pagaban con bloques de oro macizo que brillaran al sol.",
                "Según Ezequiel, lo dejaban en las cuatro esquinas de su trono, para que el Rey lo viera desde "
                "arriba, mirase por el lado que mirase.",
                "Nos costó un año entero de viajes reunir el oro. Fundimos pepitas, lingotes, anillos viejos y hasta "
                "una muela de Ezequiel, hasta juntar cuatro bloques macizos.",
                "Los pusimos sobre las cuatro losas de las esquinas. Lino quería poner también un bloque en cada "
                "lado, para que el tributo fuera mayor. Ezequiel le dio un pescozón.",
                "—Un rey cuenta su oro por las esquinas, muchacho, no por los lados. Lo que sobra es un insulto. Y "
                "deja libre el centro, que ahí no va oro.",
                "—¿Y qué va?\n—Lo que le devuelve la voz. Algo que fue suyo y que hay que ir a quitarle a quien lo "
                "guarda.\n\n(Continúa en el volumen cuarto).",
            ]),
            ('Crónicas de la Arena, IV', [
                "CRÓNICAS DE LA ARENA\n\nVolumen cuarto:\nEl corazón del centinela",
                "Lo que fue del Rey lo guardan sus centinelas. Cada uno lleva dentro un trozo del corazón de su "
                "señor: un núcleo de arenisca que late como una brasa. Es lo que les da vida.",
                "Encontramos uno medio enterrado junto a un pozo seco, y despertó al acercarnos. Su mirada quema y "
                "ciega, pero después se queda agotado, echando humo, y solo se le puede herir por la espalda.",
                "Lino casi pierde los ojos. Al final, el centinela se agrietó, parpadeó y estalló. Entre los "
                "escombros quedó su núcleo, todavía caliente, y Ezequiel lo envolvió en un paño como a un "
                "recién nacido.",
                "Volvimos al llano. Con el oro brillando en las cuatro esquinas, Ezequiel me dejó el honor: puse el "
                "núcleo en el centro de la arenisca. Fue lo último que pusimos.",
                "La arena tembló durante un rato que me pareció eterno, y luego se abrió. El Rey se alzó hasta tapar "
                "el sol. No nos reconoció: nadie que despierta así reconoce a nadie.",
                "Ezequiel ya sabía qué hacer: «Las flechas le rebotan y las espadas no le hacen nada. Hay que "
                "subírsele encima. Cuando lance el rayo de los ojos, caerá de rodillas. Entonces, a trepar».",
                "Trepamos por las muescas de su piedra y por las raíces secas de sus grietas. Tiene tres sellos de "
                "oro: uno detrás de la espinilla derecha, otro en la espalda y el último dentro de la corona.",
                "La corona no se abre hasta que caen los otros dos. Mientras trepas, el Rey intenta echarte. Si "
                "tiembla y se sacude, no te muevas. Si la piedra se agrieta y brilla bajo tus pies, apártate.",
                "Y si tiembla largo y fuerte, no hay nada que hacer: te tira a ti y a todos los demás. Toca bajar, "
                "esperar al siguiente rayo y volver a empezar.",
                "Ezequiel no llegó a ver caer el último sello. Lino y yo sí. Lo que pasó después me lo guardo. Solo "
                "diré que, desde entonces, los centinelas del desierto ya no esperan a nadie.\n\n— Fin de las "
                "Crónicas de la Arena.",
            ]),
        ],
    },
    'talasa': {
        'autor': 'El farero de Punta Gris',
        'volumenes': [
            ('Crónicas de la Marea, I', [
                "CRÓNICAS DE LA MAREA\n\nVolumen primero:\nEl faro de Punta Gris",
                "Fui farero en Punta Gris durante treinta inviernos. Desde el faro lo he visto casi todo: barcos que "
                "llegan, barcos que no vuelven y, una sola vez, a Tálasa. Esta es la historia de Nela, la que la "
                "llamó.",
                "Antes de la guerra, Tálasa llevaba el pulso del mar. Subía y bajaba con las mareas, y su "
                "respiración era el oleaje. Los pescadores la llamaban «la Madre Honda» y le dejaban la primera "
                "pesca del año.",
                "Cuando los regentes juraron lealtad al Anverso de Dios, Tálasa juró con ellos. El agua se le volvió "
                "negra por dentro y, desde entonces, en Punta Gris la llaman la Marea Negra.",
                "Ahora el mar ya no respira: se agita a ratos, sin orden. Hay mareas que no bajan en tres días. El "
                "padre de Nela salió a faenar una mañana tranquila y no volvió.",
                "Nela buceaba mejor que nadie en la costa. Una noche subió al faro y me dijo que iba a bajar a "
                "buscar a Tálasa.",
                "—No la vas a encontrar en la orilla —le avisé—. Tálasa no sube a los charcos. Vive donde el agua te "
                "cubre diez veces o más, y necesita mar abierto alrededor para moverse.",
                "—¿Y en un lago? —preguntó.\n—En un lago grande, si es hondo de verdad, quizá. Pero mejor en el mar. "
                "Allá abajo es su casa, y es allí donde tendrás que pelear.",
                "Le conté lo que decían los pocos ahogados que volvieron: cerca de Tálasa se respira bajo el agua y "
                "se nada como un pez. Pero, si intentas salir, ella no te deja marchar.\n\n(Continúa en el "
                "volumen segundo).",
            ]),
            ('Crónicas de la Marea, II', [
                "CRÓNICAS DE LA MAREA\n\nVolumen segundo:\nLos templos ahogados",
                "En el fondo del mar hay templos que no levantó ningún hombre. Son enormes, de piedra verde, y los "
                "guardan peces de un solo ojo que disparan rayos a quien se acerca.",
                "—Los levantaron para ella —me dijo Nela al volver de su primera inmersión—. Para los días en que "
                "todavía era la Madre Honda.",
                "Me trajo un trozo de aquella piedra. Había dos clases: una clara, del color del agua en la orilla, "
                "y otra oscura, casi negra, como el mar a medianoche. Nela solo quería la oscura.",
                "—La clara es para las paredes —me explicó—. La oscura es para el suelo que ella pisa. En el "
                "templo, el suelo del altar es todo de esa.",
                "Tardó un mes en sacar suficiente sin que los guardianes la mataran. Bajó la piedra oscura a una "
                "hondonada del fondo, lejos de la costa, y la asentó en un cuadrado de tres por tres.",
                "—¿Y si sube el temporal y te la lleva? —le pregunté.\n—No le hará falta. Cuando Tálasa suba, se lo "
                "llevará todo ella.\n\n(Continúa en el volumen tercero).",
            ]),
            ('Crónicas de la Marea, III', [
                "CRÓNICAS DE LA MAREA\n\nVolumen tercero:\nLuz para el fondo",
                "Allí abajo no arde nada. Ni antorchas ni velas: el agua las apaga al instante. Nela lo sabía, pero "
                "aun así me pidió luz para el altar.",
                "—La Madre Honda no ve como nosotros —me explicó—. Ve las luces. Y, desde lo hondo, solo reconoce "
                "las suyas.",
                "Las suyas eran las de los templos: linternas que brillan bajo el agua sin fuego y no se apagan "
                "nunca. Nela arrancó cuatro de los muros, una por una, con los guardianes a su espalda.",
                "Las puso en las cuatro esquinas de la piedra oscura. Le pregunté si no quería poner más, en los "
                "lados, para que se viera mejor.",
                "—Los lados se quedan con agua y nada más —me contestó—. Ella entra y sale por ahí. Si los tapas, no "
                "encuentra el camino.",
                "—¿Y el centro?\n—El centro es para su corazón.\n\n(Continúa en el volumen cuarto).",
            ]),
            ('Crónicas de la Marea, IV', [
                "CRÓNICAS DE LA MAREA\n\nVolumen cuarto:\nEl corazón del mar",
                "Hay una cosa que el mar da muy pocas veces: un corazón, una perla azul que late como si estuviera "
                "viva. Nela encontró uno en el cofre de un barco hundido, abrazado por el esqueleto de un capitán.",
                "Lo envolvió en conchas de nautilo que fue recogiendo durante meses entre los naufragios. Cuando "
                "terminó, el corazón quedó dentro de una jaula de conchas que respiraba agua.",
                "—Esto es lo que mantenía el pulso del mar —me dijo—. Si se lo devuelvo, tendrá que venir a "
                "buscarlo.",
                "Bajó al amanecer. Con las cuatro luces encendidas sobre la piedra oscura, puso el corazón en el "
                "centro. Fue lo último que puso. Desde el faro vi cómo el mar se volvía negro en un círculo enorme.",
                "Lo que sigue me lo contó ella. Tálasa subió de las profundidades: un pulpo inmenso, hecho de agua "
                "negra, con seis brazos larguísimos. El altar había desaparecido.",
                "La cabeza no sentía nada mientras le quedara un brazo entero. Nela tuvo que cortarlos uno a uno, y "
                "volvían a crecer al rato. Solo cuando cayeron los seis, la cabeza quedó al descubierto unos "
                "instantes.",
                "Cuando Tálasa la agarró con un brazo y la arrastró hacia su boca, Nela cortó ese brazo y quedó "
                "libre. Cuando giró sobre sí misma para atraerla, nadó contra la corriente.",
                "Ya herida, Tálasa soltó una nube de tinta que dejaba ciego a quien la tocaba y un banco de crías "
                "que mordían. Nela intentó salir a respirar, y un brazo la volvió a hundir.",
                "Nela volvió a la playa al día siguiente, sola, con el pelo blanco. Nunca me dijo cómo acabó. Pero "
                "esa noche, por primera vez en años, la marea bajó a su hora.\n\n— Fin de las Crónicas de la Marea.",
            ]),
        ],
    },
}


def snbt(texto):
    return "'" + texto.replace('\\', '\\\\').replace("'", "\\'") + "'"


def libro(titulo, autor, paginas):
    pags = ','.join(snbt(json.dumps({'text': p}, ensure_ascii=False)) for p in paginas)
    etiqueta = '{title:%s,author:%s,generation:0,resolved:0b,pages:[%s]}' % (
        json.dumps(titulo, ensure_ascii=False), json.dumps(autor, ensure_ascii=False), pags)
    return {'type': 'minecraft:item', 'name': 'minecraft:written_book', 'weight': 1,
            'functions': [{'function': 'minecraft:set_nbt', 'tag': etiqueta}]}


def poner_grupo(ruta, grupo):
    with open(ruta, encoding='utf-8') as f:
        tabla = json.load(f)
    tabla['pools'] = [p for p in tabla['pools'] if p.get('name') != 'cronica'] + [grupo]
    with open(ruta, 'w', encoding='utf-8') as f:
        json.dump(tabla, f, indent=2, ensure_ascii=False)
        f.write('\n')


def quitar_grupo(ruta):
    with open(ruta, encoding='utf-8') as f:
        tabla = json.load(f)
    tabla['pools'] = [p for p in tabla['pools'] if p.get('name') != 'cronica']
    with open(ruta, 'w', encoding='utf-8') as f:
        json.dump(tabla, f, indent=2, ensure_ascii=False)
        f.write('\n')


def main():
    for jefe, datos in CRONICAS.items():
        libros = []
        for titulo, paginas in datos['volumenes']:
            assert len(titulo) <= 32, titulo
            for i, p in enumerate(paginas):
                if len(p) > MAX_PAGINA:
                    print(f'AVISO: {titulo}, página {i + 1}: {len(p)} caracteres')
            libros.append(libro(titulo, datos['autor'], paginas))
        for n in (1, 2, 3, 4):
            poner_grupo(os.path.join(RAIZ, f'tesoro_{jefe}_{n}.json'),
                        {'name': 'cronica', 'rolls': 1, 'bonus_rolls': 0, 'entries': libros})
        quitar_grupo(os.path.join(RAIZ, f'ruinas_{jefe}.json'))
        print(jefe, 'ok:', len(libros), 'volúmenes')


if __name__ == '__main__':
    main()
