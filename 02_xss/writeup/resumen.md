# 02 · XSS almacenado en el concepto de una transferencia

En VulnBank puedes hacer una transferencia poniendo un concepto ("alquiler mayo", lo que sea), y
ese concepto luego aparece en tu lista de movimientos. El problema es que el concepto se pinta en
la página tal cual, sin limpiarlo. Así que en vez de un texto normal puedes meter código
JavaScript, y ese código se ejecuta en el navegador de quien mire los movimientos. Eso es un XSS
(Cross-Site Scripting). Como el concepto queda guardado en la base de datos, es de la variante
*almacenada*, la más peligrosa: no hay que engañar a nadie con un enlace raro, basta con que la
víctima abra una página normal.

Es la misma familia de fallo que la inyección SQL: mezclar datos con código. Allí metíamos texto
del usuario dentro de una consulta SQL; aquí lo metemos dentro del HTML de la página, y el
navegador no distingue "lo que el usuario quería escribir" de "una instrucción".

## Dónde está el fallo

La lista de movimientos ([`index.html`](../src/main/resources/static/index.html)) pide los datos a
la API y los mete en el DOM con `innerHTML`:

```js
fila.innerHTML = '<span>' + m.CONCEPTO + '</span>' +
                 '<span class="' + signo + '">' + m.IMPORTE + ' €</span>';
```

`innerHTML` interpreta el string como HTML. Si `m.CONCEPTO` trae etiquetas, el navegador las trata
como etiquetas de verdad. El backend tampoco ayuda: [`MovimientosController`](../src/main/java/com/cibernati/vulnbank/MovimientosController.java)
guarda y devuelve el concepto sin tocarlo, así que el veneno viaja entero desde que se crea la
transferencia hasta que se pinta.

Un detalle que despista a mucha gente: si metes `<script>alert(1)</script>` **no pasa nada**. El
navegador, al asignar por `innerHTML`, inserta la etiqueta `<script>` pero no la ejecuta (es una
regla vieja del estándar). Por eso los payloads reales casi nunca usan `<script>` directo, sino
una etiqueta con un manejador de evento. El clásico:

```html
<img src=x onerror="alert(document.cookie)">
```

Se inserta una imagen con una URL que no existe (`src=x`), la carga falla, salta el evento
`onerror`, y ahí corre tu JavaScript. En este caso saca las cookies por pantalla; un atacante de
verdad se las mandaría a su propio servidor para robar la sesión.

## Por qué es tan grave

El JavaScript inyectado corre con la identidad de la víctima, dentro de su sesión. Puede leer sus
cookies y robarle la sesión, hacer peticiones en su nombre (más transferencias, cambios de
contraseña), leer lo que hay en pantalla o registrar lo que teclea. Y en un banco el escenario es
feo de verdad: imagina que alguien te hace una transferencia de 1 céntimo con un concepto
malicioso; el veneno se ejecuta solo con que tú abras tus movimientos, en una web en la que
confías y con tu sesión abierta.

## Un poco de historia

El caso que hizo famoso al XSS almacenado es el **gusano Samy** (octubre de 2005). Samy Kamkar,
con 19 años, vio que MySpace no limpiaba bien los perfiles y metió un script en el suyo. El script
hacía que cualquiera que viera su perfil lo añadiera como amigo, se pusiera "but most of all, samy
is my hero" en el perfil, y —lo importante— **copiara el propio script en su perfil**. Cada visita
propagaba el gusano. En **20 horas superó el millón de infectados**, el virus de propagación más
rápida de la historia, y MySpace (entonces la red social más grande del mundo) tuvo que tirar la
web entera para pararlo. A Kamkar lo acabó visitando el Servicio Secreto y se declaró culpable de
un delito grave. Con el tiempo se hizo investigador de seguridad de los respetados.

El otro clásico es el gusano **onMouseOver de Twitter** (septiembre de 2010): un fallo dejaba
inyectar código que se disparaba con solo **pasar el ratón por encima** de un tuit, sin hacer clic.
Empezó como bromas de tuits arcoíris y acabó en un gusano que redirigía a webs de encuestas y se
replicaba solo, con víctimas de alto perfil como el secretario de prensa de Obama.

Que dos de los peores gusanos de la web sean XSS dice mucho: parece un fallo "de broma" (¿un
`alert`? ¿y qué?) hasta que alguien lo convierte en algo que se propaga solo o te vacía la cuenta.

## Los tres sabores de XSS

- **Almacenado** (el de este laboratorio): el payload se guarda en el servidor y golpea a todo el
  que ve el contenido. El más grave.
- **Reflejado**: el payload va en la URL o en un formulario y se refleja en la respuesta de esa
  petición. Hay que engañar a la víctima para que pinche un enlace preparado.
- **Basado en DOM**: el fallo está en el propio JavaScript del cliente, que coge algo del usuario
  y lo mete en el DOM sin limpiar. Nuestro caso tiene mucho de esto, porque el sink es un
  `innerHTML` en el navegador.

## Cómo se arregla

No volver a tratar la entrada del usuario como HTML: se muestra como **texto**. En JavaScript puro
basta cambiar el sink para no usar `innerHTML` con el dato del usuario:

```js
const fila = document.createElement('div');
fila.className = 'mov';
const c = document.createElement('span');
c.textContent = m.CONCEPTO;        // el concepto va como texto, no como HTML
const imp = document.createElement('span');
imp.textContent = m.IMPORTE + ' €';
fila.append(c, imp);
```

`textContent` mete el contenido como texto plano: si el concepto trae `<img onerror>`, se ve
literalmente escrito en la página, no se ejecuta.

En el stack real esto suele resolverlo el framework si no te peleas con él:

- **Angular** escapa por defecto todo lo que interpolas con `{{ }}`. El XSS reaparece cuando
  alguien usa `[innerHTML]` con contenido del usuario o llama a `bypassSecurityTrustHtml` para
  "que se vea el HTML". Ese método es justo lo que hay que vigilar en una revisión de código
  Angular.
- **Thymeleaf/JSP** en servidor: `th:text` escapa, `th:utext` no.
- Como capa extra está la cabecera **Content-Security-Policy**, que limita qué scripts puede
  ejecutar la página aunque se cuele un payload. Red de seguridad, no el arreglo principal.

Un matiz importante: el arreglo va en la **salida** (al pintar), no filtrando en la entrada. El
mismo dato puede acabar en un HTML, en un atributo, en una URL o dentro de JavaScript, y cada
contexto se escapa distinto; escapar donde se muestra es lo que funciona de verdad.

## Cómo probarlo

Arranca la app desde la carpeta `02_xss/`:

```bash
cd 02_xss
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

Abre `http://localhost:8080`. Verás una lista de movimientos de ejemplo y un formulario de "Nueva
transferencia".

Primero lo normal: pon concepto "prueba" e importe 10, dale a Enviar. Aparece como un movimiento
más. Bien.

Ahora el ataque. En el campo *concepto* pega esto, un importe cualquiera, y Enviar:

```html
<img src=x onerror="alert('XSS en ' + document.domain)">
```

En cuanto se recarga la lista salta un `alert` con el dominio de la página: es tu código
ejecutándose dentro de VulnBank. Y como el movimiento queda guardado, recarga con F5 y vuelve a
saltar: le saltaría a cualquiera que abra la lista.

Para verlo en plan robo de sesión, prueba `<img src=x onerror="alert(document.cookie)">`, que
muestra las cookies (lo que un atacante robaría).

Si quieres mirarlo por debajo, la API está en `http://localhost:8080/api/movimientos`: el GET
devuelve el JSON con el concepto sin escapar, la prueba de que el veneno viaja intacto.

Para confirmar el arreglo, cambia el `innerHTML` de `index.html` por la versión con `textContent`,
reinicia y repite: el `<img onerror>` se ve escrito como texto y el `alert` ya no salta, pero los
movimientos normales se siguen viendo igual.

## Para leer más

- [OWASP – Cross Site Scripting Prevention Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Cross_Site_Scripting_Prevention_Cheat_Sheet.html)
- [Samy (computer worm) – Wikipedia](https://en.wikipedia.org/wiki/Samy_(computer_worm))
- [The names and faces behind the ‘onMouseOver’ Twitter worm – Graham Cluley](https://grahamcluley.com/names-faces-twitter-worm-attack/)
- [PortSwigger Web Security Academy – Cross-site scripting](https://portswigger.net/web-security/cross-site-scripting)
