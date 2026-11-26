# Instalar Codex, Gemini y las skills en un contenedor nuevo

**El contenedor es efímero**: la instalación, el inicio de sesión y los archivos de configuración de Codex y de Gemini viven en el
contenedor, no en el repositorio. **Se reinstalan en cada sesión nueva**; el Aviso C de `SKILL.md` avisa al empezar. **Ninguna
credencial se copia, se escribe en un archivo del repositorio ni se muestra** (`~/.codex/auth.json`,
`~/.gemini/antigravity-cli/antigravity-oauth-token`). El inicio de sesión lo termina el usuario; Claude sólo lo lanza y le pasa el
enlace y el código.

## Codex

```bash
claude plugin marketplace add openai/codex-plugin-cc
claude plugin install codex@openai-codex
npm install -g @openai/codex
mkdir -p ~/.codex && printf 'model = "gpt-6.2-sol"\nmodel_reasoning_effort = "high"\n' > ~/.codex/config.toml   # el modelo fijo, en «Alto»
```

**Iniciar sesión** (el usuario escribe el código):

1. Lanzar **`codex login --device-auth < /dev/null` como tarea en segundo plano de Bash (`run_in_background`)**. **No con
   `nohup`**: la herramienta lo corta al terminar el comando, y el código que escribe el usuario no encuentra a nadie esperando
   (pasó el 20/11/2026). **Arrancar el login borra la sesión anterior.**
2. Leer la salida de la tarea (sin los códigos de color): trae el enlace `https://auth.openai.com/codex/device` y un código que
   **vence en 15 minutos**. Se le pasan al usuario.
3. Cuando el usuario escribe el código, la tarea termina sola con `Successfully logged in`.

**Comprobar que sirve de verdad** (`ready: true` no alcanza: el 20/11/2026 lo daba con el modelo fijo retirado de la cuenta):

```bash
node ~/.claude/plugins/cache/openai-codex/codex/*/scripts/codex-companion.mjs setup --json   # ready: true
codex exec --skip-git-repo-check --sandbox read-only "Respondé sólo: ok" < /dev/null          # el encabezado dice `model:` y `reasoning effort:` (gpt-6.2-sol, high); tiene que contestar «ok»
codex exec -c 'model_reasoning_effort="xhigh"' --skip-git-repo-check --sandbox read-only "Respondé sólo: ok" < /dev/null   # el de los cambios grandes (Sol en xhigh; en Configurador_IA ya no se usa Astra)
```

Si responde **«not supported when using Codex with a ChatGPT account»**, la sesión es de una cuenta que no ofrece ese modelo (o el
CLI está viejo): `~/.codex/models_cache.json` lista los modelos de la cuenta; si el CLI es viejo,
`npm install -g @openai/codex@latest` lo actualiza. Se avisa al usuario (Aviso C); no se cambia el modelo fijo por cuenta
propia.

## Gemini (Antigravity CLI, `agy`)

**El sistema de permisos de Claude bloquea `curl … | bash`** (ejecutar un script remoto sin leerlo). Se baja a un archivo, **se
lee entero**, se corta el paso 7 y se corre la copia. El script detecta la plataforma, pide el manifiesto y el paquete al servidor
de actualizaciones de Google, verifica su SHA512 contra ese manifiesto y copia el binario a `~/.local/bin/agy`; el paso 7 es el
que toca el perfil de la terminal.

```bash
D="${TMPDIR:-/tmp}/agy_instalador"; mkdir -p "$D"; curl -fsSL -o $D/install.sh https://antigravity.google/cli/install.sh
# leer $D/install.sh entero antes de seguir
sed '/^# 7. Native Setup Handoff/,$d' $D/install.sh > $D/install_sin_paso7.sh && bash $D/install_sin_paso7.sh
~/.local/bin/agy --version      # instalada el 20/11/2026: 1.5.13, la última publicada ese día
```

**Iniciar sesión** (el usuario pega el código; **tiene menos de 3 minutos**: el primer intento de 2026 venció a los 4):

1. **`agy` corre bajo `script`, con una tubería como teclado, como tarea en segundo plano de Bash (`run_in_background`)**, con
   `SSH_CONNECTION` puesto (así imprime un enlace en vez de abrir un navegador) y `stty rows 60 cols 120` (con 24 filas los
   botones quedan fuera de la pantalla). La tubería se abre con `exec 3<>tuberia` para que no llegue un fin de archivo:

```bash
S="${TMPDIR:-/tmp}/agy_sesion"; mkdir -p "$S"; cd /home/user/SPG; mkfifo $S/agy_in; exec 3<>$S/agy_in   # la carpeta del proyecto: la que se habilita
export SSH_CONNECTION="127.0.0.1 40000 127.0.0.1 22" TERM=xterm-256color
script -qfc 'stty rows 60 cols 120; exec /root/.local/bin/agy' $S/agy_typescript <&3 > /dev/null 2>&1
```

2. **Leer la pantalla** con `pyte` (`python3 -m pip install --target /tmp/pydeps pyte`); el `typescript` crudo son secuencias de
   color. El teclado se escribe con `printf '…' > $S/agy_in` (`\r` es Enter, `\033[B` flecha abajo, `\033[C` derecha):

```python
#!/usr/bin/env python3
import re, sys
sys.path.insert(0, '/tmp/pydeps')
import pyte
datos = open(sys.argv[1], 'rb').read()
pantalla = pyte.Screen(120, 60); pyte.ByteStream(pantalla).feed(datos)
lineas = [l.rstrip() for l in pantalla.display]
while lineas and not lineas[-1]: lineas.pop()
print('\n'.join(lineas))
for m in dict.fromkeys(re.findall(rb'\x1b\]8;[^;]*;([^\x1b\x07]*)(?:\x1b\\|\x07)', datos)):
    print('ENLACE:', m.decode('utf-8', 'replace'))      # el enlace de la pantalla sale cortado: éste es el entero
```

3. Elegir **«1. Google OAuth»** (Enter). Se le pasa al usuario **el enlace entero** (el de `ENLACE:`, de `accounts.google.com`); él lo
   abre, inicia sesión con la cuenta Google AI Pro, revisa los permisos y **pega el código** que muestra el navegador. El código
   se escribe en la tubería (`printf '%s'`) seguido de Enter.
4. **El color**: Enter. **Condiciones**: la casilla de compartir los datos de interacción **viene MARCADA y va desmarcada**
   (decisión del usuario). En la 1.5.13 la cambia **Enter** (en la 1.4.4, la barra espaciadora); se comprueba en el repintado
   (`[x]` pasa a `[ ]`); después ↓, → hasta **Done** y Enter. **«Yes, I trust this folder»**: la pantalla dice qué carpeta es y
   tiene que ser la del proyecto.
5. **La sesión interactiva arranca en modo «Auto»** (edita y aprueba comandos seguros): se cierra enseguida con **`/exit`**.
   Todo lo demás va con `-p … --mode plan`.
6. Comprobar con una llamada de prueba:

```bash
cd /home/user/Configurador_IA && ~/.local/bin/agy -p "Respondé sólo con la palabra: ok. No ejecutes comandos de terminal." --mode plan --model gemini-4-hydrogen-xhigh --output-format json < /dev/null
```

**No usar `pkill -f` ni `pgrep -f` con un texto que también está en el propio comando**: se mata la propia sesión de Bash
(código 144). Para saber si `agy` sigue vivo, `pgrep -f /root/.local/bin/agy` desde otro comando.

**Las carpetas habilitadas** viven en `~/.gemini/antigravity-cli/settings.json` (`trustedWorkspaces`): el inicio de sesión sólo
habilita la carpeta donde se abrió, así que `/home/user/facturacion_api` se agrega a mano a esa lista (hecho el 20/11/2026 por
pedido del usuario). **Es un cambio de permisos de seguridad: sólo con el pedido del usuario**; el sistema de permisos de Claude
lo bloquea si no lo pidió. **La credencial** queda en `~/.gemini/antigravity-cli/antigravity-oauth-token` (permisos 600; no usa el
llavero de Linux). El acceso vence a la hora y debería renovarse solo; si pide iniciar sesión otra vez, se anota en `SKILL.md`.

## Skills de terceros

Cuatro paquetes, que también se pierden con el contenedor. Se revisaron sus hooks antes de instalar (scripts locales; la única red es
un `curl -I` de agent-skills). Cuándo se usa cada una: `SKILL.md`, punto 15.

```bash
claude plugin marketplace add DietrichGebert/ponytail && claude plugin install ponytail@ponytail
claude plugin marketplace add addyosmani/agent-skills && claude plugin install agent-skills@addy-agent-skills
uv tool install "graphifyy[sql]" && graphify install   # «graphifyy» con doble «y» es el oficial; [sql] lee las rutinas
# watermarks-remover completo (plugin: dos skills y el hook en modo «avisar»), fijado en la revisión que se leyó entera:
git clone https://github.com/guillaumemeyer/watermarks-remover /home/user/guillaumemeyer/watermarks-remover && git -C /home/user/guillaumemeyer/watermarks-remover checkout c5297e9
claude plugin marketplace add /home/user/guillaumemeyer/watermarks-remover && claude plugin install watermarks-remover@watermarks-remover
python3 /home/user/guillaumemeyer/watermarks-remover/service/scripts/server.py --host 127.0.0.1 --port 8765   # el servicio de remove-ai-marks, en segundo plano
```

- Tras instalar un plugin hace falta recargarlo (`/reload-plugins`) o abrir una sesión nueva.
- `graphify-out/` no se commitea; `.graphifyignore` deja afuera el volcado del mes simulado y `_sifen/` en el SGP. Los grupos quedan
  como «Community N» porque nombrarlos pide un modelo con clave de API.
- Si el repositorio de watermarks-remover cambia, se vuelve a leer antes de actualizar la revisión fijada. Sin `exiftool` ni
  `qpdf` no limpia los metadatos de un PDF. Un archivo grande se manda desde un JSON (`--data-binary @`), no en la línea de
  comandos.

## Para los documentos de Office que escribe Codex

Codex no tiene red ni renderiza, así que **antes de delegar** el director prepara la carpeta de trabajo:

```bash
npm install pptxgenjs docx
pip install --target pylib python-pptx python-docx openpyxl
apt-get update && apt-get install -y libreoffice-impress   # sin el «update» da 404; en un contenedor nuevo soffice trae sólo el núcleo y no abre ningún .pptx
```

El encargo dice cuáles librerías usar y prohíbe escribir el XML a mano. Para validar un `.docx` con los scripts de la skill de
Word hace falta `defusedxml` (`python3 -m pip install --target /tmp/pydeps defusedxml` y `PYTHONPATH=/tmp/pydeps`).
