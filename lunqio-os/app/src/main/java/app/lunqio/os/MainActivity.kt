package app.lunqio.os

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
 private val p by lazy { getSharedPreferences("lunqio",MODE_PRIVATE) }
 private val dark get()=p.getBoolean("dark",true)
 private val fg get()=if(dark) Color.WHITE else 0xff202638.toInt()
 private val bg get()=if(dark) 0xff101521.toInt() else 0xffedf1f8.toInt()
 private lateinit var grid:GridLayout
 private lateinit var search:EditText
 private var all=false
 override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); render() }
 override fun onResume() { super.onResume(); if(::grid.isInitialized) render() }
 private fun render() {
  val root=LinearLayout(this).apply { orientation=1; setPadding(20,28,20,18); setBackgroundColor(bg) }
  val head=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
  head.addView(TextView(this).apply { text="Lunqio"; textSize=30f; typeface=Typeface.DEFAULT_BOLD; setTextColor(fg) },LinearLayout.LayoutParams(0,-2,1f))
  head.addView(btn("⚙"){ startActivity(Intent(this,SettingsActivity::class.java)) })
  head.addView(btn("⋮"){ menu() }); root.addView(head)
  root.addView(TextView(this).apply { text=(p.getString("mode","Hybrid")?:"Hybrid")+"  •  Liquid Glass"; setTextColor(0xffaebbd0.toInt()); setPadding(2,2,0,14) })
  search=EditText(this).apply { hint="Поиск приложений"; setSingleLine(); textSize=15f; setTextColor(fg); setHintTextColor(0xff9aa7ba.toInt()); setPadding(18,12,18,12); background=shape(if(dark) 0xff303b50.toInt() else Color.WHITE,28f) }
  root.addView(search,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=12 })
  grid=GridLayout(this).apply { columnCount=4 }
  root.addView(ScrollView(this).apply { addView(grid) },LinearLayout.LayoutParams(-1,0,1f))
  val dock=LinearLayout(this).apply { gravity=Gravity.CENTER; background=shape(if(dark) 0xaa303b50.toInt() else 0xddffffff.toInt(),28f); setPadding(6,7,6,7) }
  dock.addView(dockBtn("▦","Приложения"){ all=!all; fill() })
  dock.addView(dockBtn("⌕","Поиск"){ search.requestFocus(); (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT) })
  dock.addView(dockBtn("⚙","Настройки"){ startActivity(Intent(this,SettingsActivity::class.java)) })
  root.addView(dock,LinearLayout.LayoutParams(-1,-2).apply { topMargin=12 })
  setContentView(root)
  search.addTextChangedListener(SimpleWatcher { fill() }); fill()
 }
 private fun fill() {
  if(!::grid.isInitialized) return
  grid.removeAllViews()
  val pm=packageManager
  val apps=pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),PackageManager.MATCH_ALL)
   .filter { it.activityInfo.packageName!=packageName }.sortedBy { it.loadLabel(pm).toString().lowercase() }
  val q=search.text.toString().lowercase()
  val shown=apps.filter { (all || q.isNotEmpty()) && it.loadLabel(pm).toString().lowercase().contains(q) }.let { if(all||q.isNotEmpty()) it else apps.take(12) }
  shown.forEach { a ->
   val item=LinearLayout(this).apply { orientation=1; gravity=Gravity.CENTER; setPadding(3,10,3,10); isClickable=true }
   item.addView(ImageView(this).apply { setImageDrawable(a.loadIcon(pm)) },LinearLayout.LayoutParams(48,48))
   item.addView(TextView(this).apply { text=a.loadLabel(pm); textSize=11f; gravity=Gravity.CENTER; setTextColor(fg); maxLines=2; setPadding(0,5,0,0) })
   item.setOnClickListener { startActivity(pm.getLaunchIntentForPackage(a.activityInfo.packageName)) }
   item.setOnLongClickListener { startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+a.activityInfo.packageName))); true }
   grid.addView(item,GridLayout.LayoutParams().apply { width=0; columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f) })
  }
 }
 private fun btn(s:String,act:()->Unit)=TextView(this).apply { text=s; textSize=25f; setTextColor(fg); gravity=Gravity.CENTER; setPadding(12,4,12,4); setOnClickListener{act()} }
 private fun dockBtn(s:String,t:String,act:()->Unit)=TextView(this).apply { text="$s\n$t"; textSize=11f; gravity=Gravity.CENTER; setTextColor(fg); setPadding(12,4,12,4); setOnClickListener{act()} }
 private fun shape(c:Int,r:Float)=GradientDrawable().apply { setColor(c); cornerRadius=r }
 private fun menu() { AlertDialog.Builder(this).setTitle("Lunqio OS").setItems(arrayOf("Настройки","Сменить стиль","Обои","О приложении")) { _,i -> when(i) { 0->startActivity(Intent(this,SettingsActivity::class.java)); 1->choose(); 2->startActivity(Intent(Intent.ACTION_SET_WALLPAPER)); 3->AlertDialog.Builder(this).setMessage("Lunqio OS 1.0").setPositiveButton("OK",null).show() } }.show() }
 private fun choose() { val a=arrayOf("Hybrid","Apple","Samsung"); AlertDialog.Builder(this).setTitle("Стиль").setSingleChoiceItems(a,a.indexOf(p.getString("mode","Hybrid"))) { d,i->p.edit().putString("mode",a[i]).apply(); d.dismiss(); render() }.setNegativeButton("Отмена",null).show() }
}
