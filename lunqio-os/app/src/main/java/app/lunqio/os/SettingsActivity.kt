package app.lunqio.os
import android.app.*
import android.app.role.RoleManager
import android.content.*
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.*

class SettingsActivity:Activity() {
 private val p by lazy { getSharedPreferences("lunqio",MODE_PRIVATE) }
 private val dark get()=p.getBoolean("dark",true)
 private val fg get()=if(dark) Color.WHITE else 0xff202638.toInt()
 override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); render() }
 private fun render() {
  val root=LinearLayout(this).apply { orientation=1; setPadding(22,28,22,22); setBackgroundColor(if(dark) 0xff101521.toInt() else 0xffedf1f8.toInt()) }
  root.addView(TextView(this).apply { text="Настройки Lunqio"; textSize=28f; typeface=Typeface.DEFAULT_BOLD; setTextColor(fg); setPadding(0,0,0,20) })
  row(root,"Стиль интерфейса",p.getString("mode","Hybrid")?:"Hybrid") { choose("mode",arrayOf("Hybrid","Apple","Samsung")) }
  row(root,"Тема",if(dark) "Тёмная" else "Светлая") { p.edit().putBoolean("dark",!dark).apply(); render() }
  row(root,"Главный экран телефона",if(isDefaultHome()) "Lunqio уже выбран" else "Нажмите, чтобы выбрать Lunqio") { openHomeChooser() }
  row(root,"Обои","Открыть системные обои") { try { startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) } catch(e:Exception) {} }
  row(root,"О приложении","Lunqio OS 1.0") { AlertDialog.Builder(this).setMessage("Lunqio OS — Android launcher.").setPositiveButton("OK",null).show() }
  setContentView(root)
 }
 private fun openHomeChooser() {
  try {
   if(Build.VERSION.SDK_INT>=29) {
    val rm=getSystemService(RoleManager::class.java)
    if(rm!=null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
     if(rm.isRoleHeld(RoleManager.ROLE_HOME)) {
      AlertDialog.Builder(this)
       .setTitle("Главный экран")
       .setMessage("Lunqio уже выбран главным экраном. Хотите открыть системные настройки приложений главного экрана?")
       .setPositiveButton("Открыть настройки") { _,_-> openLegacyHomeSettings() }
       .setNegativeButton("Закрыть",null).show()
     } else {
      startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME),701)
     }
     return
    }
   }
   openLegacyHomeSettings()
  } catch(e:Exception) {
   openLegacyHomeSettings()
  }
 }
 private fun openLegacyHomeSettings() {
  try { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
  catch(e:Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
 }
 private fun isDefaultHome():Boolean {
  if(Build.VERSION.SDK_INT>=29) {
   val rm=getSystemService(RoleManager::class.java)
   if(rm!=null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) return rm.isRoleHeld(RoleManager.ROLE_HOME)
  }
  val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
  return packageManager.resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName==packageName
 }
 override fun onResume() { super.onResume(); if(::class.java != null) { /* refresh displayed status on return */ } }
 private fun row(root:LinearLayout,title:String,value:String,click:()->Unit) {
  val b=LinearLayout(this).apply { orientation=1; setPadding(18,15,18,15); background=GradientDrawable().apply { setColor(if(dark) 0xff293448.toInt() else Color.WHITE); cornerRadius=25f }; setOnClickListener{click()} }
  b.addView(TextView(this).apply { text=title; textSize=16f; typeface=Typeface.DEFAULT_BOLD; setTextColor(fg) })
  b.addView(TextView(this).apply { text=value; textSize=13f; setTextColor(if(dark) 0xffb7c3d6.toInt() else 0xff657188.toInt()); setPadding(0,5,0,0) })
  root.addView(b,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=12 })
 }
 private fun choose(key:String,items:Array<String>) { AlertDialog.Builder(this).setTitle("Выберите стиль").setSingleChoiceItems(items,items.indexOf(p.getString(key,"Hybrid"))) { d,i->p.edit().putString(key,items[i]).apply(); d.dismiss(); render() }.setNegativeButton("Отмена",null).show() }
}
