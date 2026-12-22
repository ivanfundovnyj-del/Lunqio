package app.lunqio.os
import android.app.*
import android.app.role.RoleManager
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*

class SettingsActivity:Activity() {
 private val p by lazy { getSharedPreferences("lunqio",MODE_PRIVATE) }
 private val dark get()=p.getBoolean("dark",true)
 private val fg get()=if(dark) Color.WHITE else 0xff172033.toInt()
 private val muted get()=if(dark) 0xffb7c3d6.toInt() else 0xff68748a.toInt()
 private val bg get()=if(dark) 0xff0b1020.toInt() else 0xffe9eef8.toInt()
 override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); render() }
 private fun render() {
  val page=LinearLayout(this).apply { orientation=1; setPadding(20,20,20,24); setBackgroundColor(bg) }
  page.addView(TextView(this).apply { text="‹"; textSize=32f; setTextColor(fg); setOnClickListener{finish()} })
  page.addView(TextView(this).apply { text="Настройки"; textSize=32f; typeface=Typeface.create("sans-serif",Typeface.BOLD); setTextColor(fg); setPadding(0,0,0,4) })
  page.addView(TextView(this).apply { text="Настрой свой экран Lunqio"; textSize=14f; setTextColor(muted); setPadding(0,0,0,18) })
  val hero=LinearLayout(this).apply { orientation=1; setPadding(20,18,20,18); background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xff7969d9.toInt(),0xff4c78bd.toInt())).apply{cornerRadius=30f} }
  hero.addView(TextView(this).apply{text="✦  LUNQIO OS";textSize=13f;letterSpacing=.15f;setTextColor(Color.WHITE)})
  hero.addView(TextView(this).apply{text="Твой телефон.\nТвои правила.";textSize=25f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.WHITE);setPadding(0,8,0,3)})
  hero.addView(TextView(this).apply{text="Персонализируй внешний вид и быстрый доступ.";textSize=12f;setTextColor(0xffeef2ff.toInt())})
  page.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=20})
  section(page,"ВНЕШНИЙ ВИД")
  row(page,"Стиль интерфейса","iOS-inspired · Apple · Samsung") { choose("mode",arrayOf("iOS-inspired","Apple","Samsung")) }
  row(page,"Оформление",if(dark)"Тёмное оформление включено" else "Светлое оформление включено") { p.edit().putBoolean("dark",!dark).apply(); render() }
  row(page,"Обои и экран блокировки","Настроить системные обои Android") { try{startActivity(Intent(Intent.ACTION_SET_WALLPAPER))}catch(_:Exception){} }
  section(page,"УСТРОЙСТВО")
  row(page,"Главный экран телефона",if(isDefaultHome())"Lunqio выбран по умолчанию" else "Выбрать Lunqio главным экраном") { openHomeChooser() }
  row(page,"Wi‑Fi и сеть","Системные настройки подключения") { open(Settings.ACTION_WIFI_SETTINGS) }
  row(page,"Bluetooth","Подключения и устройства") { open(Settings.ACTION_BLUETOOTH_SETTINGS) }
  row(page,"Экран и яркость","Яркость, размер текста и дисплей") { open(Settings.ACTION_DISPLAY_SETTINGS) }
  row(page,"Уведомления","Разрешения и уведомления приложений") { open(Settings.ACTION_APP_NOTIFICATION_SETTINGS) }
  section(page,"О LUNQIO")
  row(page,"Версия","Lunqio OS 1.1 · Android launcher") { AlertDialog.Builder(this).setTitle("Lunqio OS").setMessage("Lunqio — кастомный главный экран для Android. Он не заменяет прошивку Android и использует системные приложения и разрешения телефона.").setPositiveButton("Понятно",null).show() }
  val scroll=ScrollView(this).apply{addView(page)}
  setContentView(scroll)
 }
 private fun section(root:LinearLayout,title:String){root.addView(TextView(this).apply{text=title;textSize=11f;letterSpacing=.13f;typeface=Typeface.DEFAULT_BOLD;setTextColor(muted);setPadding(4,8,0,9)})}
 private fun row(root:LinearLayout,title:String,value:String,click:()->Unit) {
  val b=LinearLayout(this).apply { orientation=1; setPadding(17,15,17,15); background=GradientDrawable().apply { setColor(if(dark) 0xff202a3d.toInt() else Color.WHITE); cornerRadius=23f }; setOnClickListener{click()} }
  b.addView(TextView(this).apply { text=title; textSize=15f; typeface=Typeface.DEFAULT_BOLD; setTextColor(fg) })
  b.addView(TextView(this).apply { text=value; textSize=12f; setTextColor(muted); setPadding(0,5,0,0) })
  root.addView(b,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=9 })
 }
 private fun open(action:String){try{startActivity(Intent(action))}catch(_:Exception){startActivity(Intent(Settings.ACTION_SETTINGS))}}
 private fun choose(key:String,items:Array<String>) { AlertDialog.Builder(this).setTitle("Выберите стиль").setSingleChoiceItems(items,items.indexOf(p.getString(key,"iOS-inspired"))) { d,i->p.edit().putString(key,items[i]).apply(); d.dismiss(); render() }.setNegativeButton("Отмена",null).show() }
 private fun openHomeChooser() { try { if(Build.VERSION.SDK_INT>=29){val rm=getSystemService(RoleManager::class.java);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME)){if(rm.isRoleHeld(RoleManager.ROLE_HOME)){AlertDialog.Builder(this).setTitle("Главный экран").setMessage("Lunqio уже выбран главным экраном.").setPositiveButton("Открыть настройки"){_,_->openLegacyHomeSettings()}.setNegativeButton("Закрыть",null).show()}else startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME),701);return}};openLegacyHomeSettings()}catch(_:Exception){openLegacyHomeSettings()} }
 private fun openLegacyHomeSettings(){try{startActivity(Intent(Settings.ACTION_HOME_SETTINGS))}catch(_:Exception){startActivity(Intent(Settings.ACTION_SETTINGS))}}
 private fun isDefaultHome():Boolean {if(Build.VERSION.SDK_INT>=29){val rm=getSystemService(RoleManager::class.java);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME))return rm.isRoleHeld(RoleManager.ROLE_HOME)};val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);return packageManager.resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName==packageName}
}
