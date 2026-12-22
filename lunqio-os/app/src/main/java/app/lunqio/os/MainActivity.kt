package app.lunqio.os

import android.app.*
import android.app.role.RoleManager
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle\nimport android.Manifest\nimport android.content.pm.PackageManager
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
 override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); render(); if(intent?.action==ACTION_SET_HOME || !p.getBoolean("home_prompted",false)) { p.edit().putBoolean("home_prompted",true).apply(); requestNotificationPermission(); showDefaultHomePrompt() } }
 override fun onNewIntent(intent:Intent) { super.onNewIntent(intent); setIntent(intent); if(intent.action==ACTION_SET_HOME) showDefaultHomePrompt() }
 override fun onResume() { super.onResume(); if(::grid.isInitialized) render() }
 private fun showDefaultHomePrompt() {
  if(isDefaultHome()) return
  postHomeNotification()
  if(Build.VERSION.SDK_INT>=29) {
   val rm=getSystemService(RoleManager::class.java)
   if(rm!=null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
    try { startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME),REQ_HOME); return } catch(_:Exception) {}
   }
  }
  AlertDialog.Builder(this).setTitle("Сделать Lunqio главным экраном?").setMessage("Android откроет системные настройки, где можно выбрать Lunqio в качестве приложения главного экрана.").setPositiveButton("Открыть настройки") { _,_-> try { startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS)) } catch(_:Exception) { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) } }.setNegativeButton("Позже",null).show()
 }
 private fun isDefaultHome():Boolean {
  if(Build.VERSION.SDK_INT>=29) { val rm=getSystemService(RoleManager::class.java); if(rm!=null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) return rm.isRoleHeld(RoleManager.ROLE_HOME) }
  val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
  return packageManager.resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName==packageName
 }
 private fun requestNotificationPermission() {\n  if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),REQ_NOTIFICATIONS) } else postHomeNotification()\n }\n override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray) { super.onRequestPermissionsResult(requestCode,permissions,grantResults); if(requestCode==REQ_NOTIFICATIONS && grantResults.isNotEmpty() && grantResults[0]==PackageManager.PERMISSION_GRANTED) postHomeNotification() }\n private fun postHomeNotification() {
  val nm=getSystemService(NotificationManager::class.java) ?: return
  val channel="lunqio_home_setup"
  if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(NotificationChannel(channel,"Настройка Lunqio OS",NotificationManager.IMPORTANCE_HIGH).apply { description="Напоминание выбрать Lunqio главным экраном" })
  val pi=PendingIntent.getActivity(this,41,Intent(this,MainActivity::class.java).setAction(ACTION_SET_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val n=Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("Выберите Lunqio главным экраном").setContentText("Нажмите, чтобы открыть системное подтверждение Android").setContentIntent(pi).setAutoCancel(true).addAction(Notification.Action.Builder(null,"Сделать главным",pi).build()).build()
  try { nm.notify(41,n) } catch(_:SecurityException) {}
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) { super.onActivityResult(requestCode,resultCode,data); if(requestCode==REQ_HOME && isDefaultHome()) { getSystemService(NotificationManager::class.java)?.cancel(41); Toast.makeText(this,"Lunqio выбран главным экраном",Toast.LENGTH_LONG).show() } }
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
  val apps=pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),PackageManager.MATCH_ALL).filter { it.activityInfo.packageName!=packageName }.sortedBy { it.loadLabel(pm).toString().lowercase() }
  val q=search.text.toString().lowercase()
  val shown=if(all||q.isNotEmpty()) apps.filter { it.loadLabel(pm).toString().lowercase().contains(q) } else apps.take(12)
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
 private fun menu() { AlertDialog.Builder(this).setTitle("Lunqio OS").setItems(arrayOf("Настройки","Сделать главным экраном","Сменить стиль","Обои","О приложении")) { _,i -> when(i) { 0->startActivity(Intent(this,SettingsActivity::class.java)); 1->showDefaultHomePrompt(); 2->choose(); 3->startActivity(Intent(Intent.ACTION_SET_WALLPAPER)); 4->AlertDialog.Builder(this).setMessage("Lunqio OS 1.0").setPositiveButton("OK",null).show() } }.show() }
 private fun choose() { val a=arrayOf("Hybrid","Apple","Samsung"); AlertDialog.Builder(this).setTitle("Стиль").setSingleChoiceItems(a,a.indexOf(p.getString("mode","Hybrid"))) { d,i->p.edit().putString("mode",a[i]).apply(); d.dismiss(); render() }.setNegativeButton("Отмена",null).show() }
 companion object { const val ACTION_SET_HOME="app.lunqio.os.SET_HOME"; const val REQ_HOME=701; const val REQ_NOTIFICATIONS=702 }
}
