
package br.com.motoboy.entregas

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*
import android.text.InputType
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.net.URLEncoder

class MainActivity : Activity() {

    private lateinit var db: DeliveryDb
    private lateinit var root: LinearLayout

    private val bg = Color.rgb(17, 24, 39)
    private val panel = Color.rgb(38, 52, 73)
    private val white = Color.WHITE
    private val muted = Color.rgb(203, 213, 225)
    private val green = Color.rgb(22, 163, 74)
    private val blue = Color.rgb(37, 99, 235)

    private var source = "Pizzaria"
    private var historyMode = false
    private var currentLocation: Location? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        CrashLogger.install(applicationContext)

        db = DeliveryDb(this)
        requestGps()
        showHome()
    }

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    private fun text(
        value: String,
        size: Float = 16f,
        color: Int = white,
        bold: Boolean = false
    ): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) {
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
        }

    private fun button(
        label: String,
        color: Int = blue,
        action: () -> Unit
    ): Button =
        Button(this).apply {
            text = label
            setTextColor(white)
            setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(color)
            )
            setOnClickListener { action() }
        }

    private fun field(
        hint: String,
        type: Int = InputType.TYPE_CLASS_TEXT
    ): EditText =
        EditText(this).apply {
            this.hint = hint
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
            inputType = type
            setSingleLine(true)
            backgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    Color.rgb(100, 116, 139)
                )
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }

    private fun column(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(24))
            setBackgroundColor(bg)
        }

    private fun addGap(parent: LinearLayout, h: Int = 8) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(h)))
    }

    private fun setPage(content: LinearLayout) {
        root = content
        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            addView(content)
        }
        setContentView(scroll)
    }

    private fun header(page: LinearLayout, title: String) {
        page.addView(text("MOTOBOY  •  $title", 22f, white, true))
        addGap(page, 12)
    }

    private fun label(page: LinearLayout, value: String) {
        page.addView(text(value, 13f, muted, true))
        addGap(page, 3)
    }

    private fun showHome() {
        historyMode = false

        val p = column()
        header(p, "CENTRAL DE ENTREGAS")

        p.addView(
            text(
                "Sua localização será usada como ponto de partida.",
                13f,
                muted
            )
        )

        addGap(p, 10)

        p.addView(
            button("📍  ATUALIZAR LOCALIZAÇÃO GPS", panel) {
                requestGps()
                toast("Solicitando localização do aparelho")
            }
        )

        addGap(p, 8)

        p.addView(
            button("＋  ADICIONAR PEDIDO", blue) {
                showForm()
            }
        )

        addGap(p, 8)

        // Abre a tela do mapa dentro do aplicativo
        p.addView(
            button("🗺  MINHA ROTA", green) {
                startActivity(
                    Intent(this, MapActivity::class.java)
                )
            }
        )

        addGap(p, 8)

        p.addView(
            button("HISTÓRICO DE ENTREGAS", panel) {
                showHistory()
            }
        )

        addGap(p, 16)

        val items = db.all(false)

        p.addView(
            text("PEDIDOS PENDENTES  (${items.size})", 17f, white, true)
        )

        addGap(p, 8)

        if (items.isEmpty()) {
            p.addView(
                text(
                    "Nenhuma entrega cadastrada. Toque em Adicionar Pedido para começar.",
                    14f,
                    muted
                )
            )
        }

        items.forEachIndexed { index, d ->
            p.addView(deliveryCard(d, index))
            addGap(p, 10)
        }

        setPage(p)
    }

    private fun deliveryCard(
        d: Delivery,
        index: Int
    ): LinearLayout {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))

            background =
                android.graphics.drawable.GradientDrawable().apply {
                    setColor(panel)
                    cornerRadius = dp(14).toFloat()
                }
        }

        val tag = if (d.source == "iFood") "IFOOD" else "PIZZARIA"

        card.addView(
            text(
                "${index + 1}ª ENTREGA  •  $tag",
                12f,
                if (d.source == "iFood") {
                    Color.rgb(96, 165, 250)
                } else {
                    Color.rgb(74, 222, 128)
                },
                true
            )
        )

        addGap(card, 5)

        card.addView(
            text("COMANDA #${d.orderNumber}", 23f, white, true)
        )

        card.addView(text(d.address, 15f, white, true))

        card.addView(
            text("A cobrar: R$ ${d.amount}", 15f, Color.rgb(74, 222, 128), true)
        )

        if (d.hasDrink) {
            card.addView(
                text(
                    "🥤  ATENÇÃO: TEM BEBIDA",
                    14f,
                    Color.rgb(251, 191, 36),
                    true
                )
            )
        }

        if (d.source == "iFood") {
            card.addView(
                text("Localizador: ${d.tracker}", 12f, muted)
            )
        }

        addGap(card, 6)

        card.addView(
            button("ABRIR ENDEREÇO NO GOOGLE MAPS", blue) {
                openMap(d.address)
            }
        )

        if (d.source == "iFood") {

            card.addView(
                button("COPIAR LOCALIZADOR", panel) {
                    val clip =
                        getSystemService(CLIPBOARD_SERVICE) as
                            android.content.ClipboardManager

                    clip.setPrimaryClip(
                        android.content.ClipData.newPlainText(
                            "Localizador iFood",
                            d.tracker
                        )
                    )

                    toast("Localizador copiado")
                }
            )

            card.addView(
                button("ABRIR CONFIRMAÇÃO IFOOD", panel) {
                    val clip =
                        getSystemService(CLIPBOARD_SERVICE) as
                            android.content.ClipboardManager

                    clip.setPrimaryClip(
                        android.content.ClipData.newPlainText(
                            "Localizador iFood",
                            d.tracker
                        )
                    )

                    openUrl(
                        "https://confirmacao-entrega-propria.ifood.com.br"
                    )
                }
            )
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        row.addView(
            button("↑", panel) {
                db.move(d.id, -1)
                showHome()
            },
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        row.addView(
            button("↓", panel) {
                db.move(d.id, 1)
                showHome()
            },
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        row.addView(
            button("CONCLUIR", green) {
                db.finish(d.id)
                showHome()
            },
            LinearLayout.LayoutParams(0, dp(48), 2f)
        )

        card.addView(row)

        return card
    }

    private fun LinearLayout.addView(
        view: View,
        params: LinearLayout.LayoutParams
    ) {
        super.addView(view, params)
    }

    private fun showForm() {
        source = "Pizzaria"

        val p = column()
        header(p, "NOVA ENTREGA")

        label(p, "ORIGEM DO PEDIDO")

        val sources = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
        }

        val pizza = RadioButton(this).apply {
            id = View.generateViewId()
            text = "🍕 Pizzaria"
            setTextColor(white)
            isChecked = true
        }

        val ifood = RadioButton(this).apply {
            id = View.generateViewId()
            text = "🛵 iFood"
            setTextColor(white)
        }

        sources.addView(pizza)
        sources.addView(ifood)

        val ifoodFields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        label(ifoodFields, "LOCALIZADOR IFOOD — 8 DÍGITOS")

        val tracker = field(
            "12345678",
            InputType.TYPE_CLASS_NUMBER
        )

        tracker.filters = arrayOf(
            android.text.InputFilter.LengthFilter(8)
        )

        ifoodFields.addView(tracker)

        sources.setOnCheckedChangeListener { _, checked ->
            source = if (checked == ifood.id) "iFood" else "Pizzaria"

            ifoodFields.visibility =
                if (source == "iFood") View.VISIBLE else View.GONE
        }

        p.addView(sources)

        label(p, "NÚMERO DA COMANDA")

        val order = field(
            "Ex.: 125",
            InputType.TYPE_CLASS_NUMBER
        )

        p.addView(order)
        p.addView(ifoodFields)

        label(p, "ENDEREÇO COMPLETO")

        val address = field("Rua, número, bairro e cidade")
        p.addView(address)

        label(p, "VALOR A COBRAR")

        val amount = field(
            "Ex.: 35,00",
            InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL
        )

        p.addView(amount)

        val drink = CheckBox(this).apply {
            text = "🥤 Este pedido contém bebida"
            setTextColor(white)
        }

        p.addView(drink)

        addGap(p, 12)

        p.addView(
            button("SALVAR PEDIDO", green) {

                val o = order.text.toString().trim()
                val a = address.text.toString().trim()
                val v = amount.text.toString().trim()
                val t = tracker.text.toString().trim()

                if (o.isBlank() || a.isBlank() || v.isBlank()) {
                    toast("Preencha comanda, endereço e valor")
                    return@button
                }

                if (source == "iFood" && t.length != 8) {
                    toast("Para iFood, informe o localizador de 8 dígitos")
                    return@button
                }

                db.add(o, source, t, a, v, drink.isChecked)

                (
                    getSystemService(INPUT_METHOD_SERVICE) as
                        InputMethodManager
                ).hideSoftInputFromWindow(order.windowToken, 0)

                showHome()
            }
        )

        p.addView(
            button("VOLTAR", panel) {
                showHome()
            }
        )

        setPage(p)
    }

    private fun showHistory() {
        historyMode = true

        val p = column()
        header(p, "HISTÓRICO")

        p.addView(
            button("VOLTAR ÀS ENTREGAS", blue) {
                showHome()
            }
        )

        addGap(p, 12)

        val done = db.all(true).filter { it.done }

        if (done.isEmpty()) {
            p.addView(
                text("Ainda não há entregas concluídas.", 14f, muted)
            )
        }

        done.forEach { d ->

            val c = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(panel)
            }

            c.addView(
                text("COMANDA #${d.orderNumber}", 19f, white, true)
            )

            c.addView(
                text("${d.source} • ${d.address}", 14f, muted)
            )

            c.addView(
                text("A cobrar: R$ ${d.amount}", 14f, Color.rgb(74, 222, 128))
            )

            p.addView(c)
            addGap(p, 8)
        }

        setPage(p)
    }

    private fun openRoute() {
        val items = db.all(false)

        if (items.isEmpty()) {
            toast("Cadastre pelo menos uma entrega")
            return
        }

        val origin = currentLocation
        val destination = items.last().address
        val waypoints = items.dropLast(1).joinToString("|") {
            it.address
        }

        val originText =
            if (origin != null) {
                "${origin.latitude},${origin.longitude}"
            } else {
                "Current+Location"
            }

        val url =
            "https://www.google.com/maps/dir/?api=1" +
                "&origin=${enc(originText)}" +
                "&destination=${enc(destination)}" +
                (if (waypoints.isNotBlank()) {
                    "&waypoints=${enc(waypoints)}"
                } else {
                    ""
                }) +
                "&travelmode=driving"

        openUrl(url)
    }

    private fun openMap(address: String) {
        val loc = currentLocation?.let {
            "${it.latitude},${it.longitude}"
        } ?: ""

        val url =
            "https://www.google.com/maps/dir/?api=1" +
                "&origin=${enc(loc)}" +
                "&destination=${enc(address)}" +
                "&travelmode=driving"

        openUrl(url)
    }

    private fun enc(s: String) =
        URLEncoder.encode(s, "UTF-8")

    private fun openUrl(url: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            )
        } catch (e: Exception) {
            toast("Não foi possível abrir o link")
        }
    }

    private fun requestGps() {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                10
            )
            return
        }

        try {
            val lm =
                getSystemService(Context.LOCATION_SERVICE) as LocationManager

            currentLocation =
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

        } catch (_: SecurityException) {
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (
            requestCode == 10 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            requestGps()
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
