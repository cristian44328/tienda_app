package com.example.tiendaapp

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.StringRequest
import com.example.tiendaapp.VolleySingleton
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray

class RegistrarVentaActivity : AppCompatActivity() {

    private lateinit var spnCliente: Spinner
    private lateinit var spnProducto: Spinner
    private lateinit var edtCantidad: EditText
    private lateinit var btnRegistrar: Button
    private lateinit var txtResultado: TextView
    private lateinit var progressBar: ProgressBar

    private val URL_CLIENTES = "http://10.0.2.2/tienda_db/backend/listar_clientes.php"
    private val URL_PRODUCTOS = "http://10.0.2.2/tienda_db/backend/productos.php"
    private val URL_REGISTRAR = "http://10.0.2.2/tienda_db/backend/ventas.php"

    private var listaClientes = mutableListOf<Pair<Int, String>>()
    private var listaProductos = mutableListOf<Pair<Int, String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registrar_venta)

        spnCliente = findViewById(R.id.spnCliente)
        spnProducto = findViewById(R.id.spnProducto)
        edtCantidad = findViewById(R.id.edtCantidad)
        btnRegistrar = findViewById(R.id.btnRegistrar)
        txtResultado = findViewById(R.id.txtResultado)
        progressBar = findViewById(R.id.progressBar)

        cargarClientes()
        cargarProductos()

        btnRegistrar.setOnClickListener { registrarVenta() }
    }

    private fun cargarClientes() {
        progressBar.visibility = View.VISIBLE
        val request = JsonArrayRequest(Request.Method.GET, URL_CLIENTES, null,
            { response ->
                parsearClientes(response)
                progressBar.visibility = View.GONE
            },
            { error ->
                progressBar.visibility = View.GONE
                val statusCode = error.networkResponse?.statusCode ?: "Sin código"
                val data = error.networkResponse?.data?.toString(Charsets.UTF_8) ?: "Sin cuerpo"
                val mensaje = "Mensaje: ${error.message}\nCódigo: $statusCode\nRespuesta: $data"

                AlertDialog.Builder(this)
                    .setTitle("Error cargando clientes")
                    .setMessage(mensaje)
                    .setPositiveButton("Cerrar", null)
                    .show()
            }
        )
        VolleySingleton.getInstance(this).addToRequestQueue(request)
    }


    private fun parsearClientes(response: JSONArray) {
        listaClientes.clear()
        val nombres = mutableListOf<String>()
        for (i in 0 until response.length()) {
            val obj = response.getJSONObject(i)
            val id = obj.getInt("id_cliente")
            val nombre = obj.getString("nombre")
            listaClientes.add(Pair(id, nombre))
            nombres.add(nombre)
        }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, nombres)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spnCliente.adapter = adapter
    }

    private fun cargarProductos() {
        progressBar.visibility = View.VISIBLE
        val request = JsonArrayRequest(Request.Method.GET, URL_PRODUCTOS, null,
            { response ->
                parsearProductos(response)
                progressBar.visibility = View.GONE
            },
            { error ->
                Toast.makeText(this, "Error cargando productos: ${error.message}", Toast.LENGTH_SHORT).show()
                progressBar.visibility = View.GONE
            }
        )
        VolleySingleton.getInstance(this).addToRequestQueue(request)
    }

    private fun parsearProductos(response: JSONArray) {
        listaProductos.clear()
        val nombres = mutableListOf<String>()
        for (i in 0 until response.length()) {
            val obj = response.getJSONObject(i)
            val id = obj.getInt("id_producto")
            val nombre = obj.getString("nombre")
            listaProductos.add(Pair(id, nombre))
            nombres.add(nombre)
        }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, nombres)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spnProducto.adapter = adapter
    }

    private fun registrarVenta() {
        val cantidadStr = edtCantidad.text.toString().trim()
        val cantidad = cantidadStr.toIntOrNull()

        if (cantidadStr.isEmpty()) {
            Toast.makeText(this, "Ingrese cantidad", Toast.LENGTH_SHORT).show()
            return
        }

        if (cantidad == null || cantidad <= 0) {
            Toast.makeText(this, "Cantidad inválida", Toast.LENGTH_SHORT).show()
            return
        }

        if (listaClientes.isEmpty() || listaProductos.isEmpty()) {
            Toast.makeText(this, "Espere a que se carguen los datos", Toast.LENGTH_SHORT).show()
            return
        }

        val idCliente = listaClientes[spnCliente.selectedItemPosition].first
        val idProducto = listaProductos[spnProducto.selectedItemPosition].first

        progressBar.visibility = View.VISIBLE

        val stringRequest = object : StringRequest(
            Request.Method.POST, URL_REGISTRAR,
            { response ->
                txtResultado.text = response
                progressBar.visibility = View.GONE
            },
            { error ->
                val statusCode = error.networkResponse?.statusCode ?: "Sin código"
                txtResultado.text = "Error: ${error.message} (Código: $statusCode)"
                progressBar.visibility = View.GONE
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                return hashMapOf(
                    "id_cliente" to idCliente.toString(),
                    "id_producto" to idProducto.toString(),
                    "cantidad" to cantidad.toString()
                )
            }
        }

        VolleySingleton.getInstance(this).addToRequestQueue(stringRequest)
    }
}

