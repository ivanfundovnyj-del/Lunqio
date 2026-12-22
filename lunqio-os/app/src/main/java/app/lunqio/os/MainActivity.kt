package app.lunqio.os

import android.app.*
import android.app.role.RoleManager
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.*
import android.text.TextWatcher
import android.text.Editable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
 private val p by lazy { getSharedPreferences("lunqio",MODE_PRIVATE) }
 private val dark get()=p.getBoolean("dark",true)
 private val fg get()=if(dark) Color.WHITE else 0xff172033.toInt()
 private val muted get()=if(dark) 0xffb7c3d6.toInt() else 0xff68748a.toInt()
 private val panel get()=if(dark) 0x99313b50.toInt() else 0xbfffffff.toInt()
 private val bg get()=if(dark) 0xff090d18.toInt() else 0xffe8edf7.toInt()
 private lateinit var grid:GridLayout
 private lateinit var search:EditText
 private var all=false
 override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); window.statusBarColor=Color.TRANSPARENT; window.navigationBarColor=if(dark) 0xff090d18.toInt() else 0xffe8edf7.toInt(); render(); if(intent?.action==ACTION_SET_HOME || !p.getBoolean("home_prompted",false)) { p.edit().putBoolean("home_prompted",true).apply(); requestNotificationPermission(); showDefaultHomePrompt() } }
 override fun onNewIntent(intent:Intent) { super.onNewIntent(intent); setIntent(intent); if(intent.action==ACTION_SET_HOME) showDefaultHomePrompt() }
 override fun onResume() { super.onResume(); if(::grid.isInitialized) render() }
 private fun showDefaultHomePrompt() {
  if(isDefaultHome()) return
  postHomeNotification()
  if(Build.VERSION.SDK_INT>=29) { val rm=getSystemService(RoleManager::class.java); if(rm!=null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) { try { startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME),REQ_HOME); return } catch(_:Exception) {} } }
  AlertDialog.Builder(this).setTitle("Сделать Lunqio главным экраном?").setMessage("Выбери Lunqio в системном списке приложений главного экрана.").setPositiveButton("Открыть настройки") { _,_-> startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS)) }.setNegativeButton("Позже",null).show()
 }
 private fun isDefaultHome():Boolean { if(Build.VERSION.SDK_INT>=29) { val rm=getSystemService(RoleManager::class.java); if(rm!=null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) return rm.isRoleHeld(RoleManager.ROLE_HOME) }; val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME); return packageManager.resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName==packageName }
 private fun requestNotificationPermission() { if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),REQ_NOTIFICATIONS) else postHomeNotification() }
 override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray) { super.onRequestPermissionsResult(requestCode,permissions,grantResults); if(requestCode==REQ_NOTIFICATIONS && grantResults.isNotEmpty() && grantResults[0]==PackageManager.PERMISSION_GRANTED) postHomeNotification() }
 private fun postHomeNotification() { val nm=getSystemService(NotificationManager::class.java)?:return; val ch="lunqio_home_setup"; if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(NotificationChannel(ch,"Настройка Lunqio OS",NotificationManager.IMPORTANCE_HIGH)); val pi=PendingIntent.getActivity(this,41,Intent(this,MainActivity::class.java).setAction(ACTION_SET_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE); val n=Notification.Builder(this,ch).setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("Выберите Lunqio главным экраном").setContentText("Нажмите, чтобы открыть системное подтверждение Android").setContentIntent(pi).setAutoCancel(true).addAction(Notification.Action.Builder(null,"Сделать главным",pi).build()).build(); try { nm.notify(41,n) } catch(_:SecurityException) {} }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) { super.onActivityResult(requestCode,resultCode,data); if(requestCode==REQ_HOME && isDefaultHome()) { getSystemService(NotificationManager::class.java)?.cancel(41); Toast.makeText(this,"Lunqio выбран главным экраном",Toast.LENGTH_LONG).show() } }
 private fun render() {
  val root=LinearLayout(this).apply { orientation=1; setPadding(20,18,20,12); background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(bg,if(dark) 0xff171d31.toInt() else 0xffdce7fa.toInt())) }
  val top=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
  top.addView(TextView(this).apply { text="LUNQIO"; textSize=13f; letterSpacing=.22f; typeface=Typeface.DEFAULT_BOLD; setTextColor(muted) },LinearLayout.LayoutParams(0,-2,1f))
  top.addView(circleButton("⌕"){ focusSearch() }); top.addView(circleButton("☷"){ controlCenter() }); root.addView(top)
  val date=SimpleDateFormat("EEEE, d MMMM",Locale("ru")).format(Date()).replaceFirstChar { it.uppercase() }
  root.addView(TextView(this).apply { text=date; textSize=13f; setTextColor(muted); setPadding(2,20,0,2) })
  root.addView(TextView(this).apply { text=if(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)<12) "Доброе утро ☀" else "Твой день. Твой стиль."; textSize=29f; typeface=Typeface.create("sans-serif",Typeface.BOLD); setTextColor(fg); setPadding(2,0,0,12) })
  val widgets=LinearLayout(this).apply { orientation=0; gravity=Gravity.CENTER_VERTICAL; }
  widgets.addView(widget("✦","LUNQIO","Твоя цифровая
пространство",0xff8a79ed.toInt()),LinearLayout.LayoutParams(0,132,1f).apply { rightMargin=6 })
  widgets.addView(widget("◷",SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date()),"Сегодня",0xff438fcb.toInt()),LinearLayout.LayoutParams(0,132,1f).apply { leftMargin=6 })
  root.addView(widgets)
  root.addView(TextView(this).apply { text="Приложения"; textSize=19f; typeface=Typeface.DEFAULT_BOLD; setTextColor(fg); setPadding(2,18,0,9) })
  search=EditText(this).apply { hint="Поиск приложений"; setSingleLine(); textSize=15f; setTextColor(fg); setHintTextColor(muted); setPadding(17,11,17,11); background=shape(panel,24f) }
  root.addView(search,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=10 })
  grid=GridLayout(this).apply { columnCount=4; useDefaultMargins=false }
  val sc=ScrollView(this).apply { isFillViewport=false; addView(grid) }; root.addView(sc,LinearLayout.LayoutParams(-1,0,1f))
  val dock=LinearLayout(this).apply { gravity=Gravity.CENTER; background=shape(if(dark) 0xb52a3448.toInt() else 0xdfffffff.toInt(),32f); setPadding(5,7,5,7) }
  dock.addView(dockBtn("▦","Библиотека"){ all=!all; fill() },LinearLayout.LayoutParams(0,-2,1f))
  dock.addView(dockBtn("⌕","Поиск"){ focusSearch() },LinearLayout.LayoutParams(0,-2,1f))
  dock.addView(dockBtn("⚙","Настройки"){ startActivity(Intent(this,SettingsActivity::class.java)) },LinearLayout.LayoutParams(0,-2,1f))
  root.addView(dock,LinearLayout.LayoutParams(-1,-2).apply { topMargin=10 })
  setContentView(root); search.addTextChangedListener(SimpleWatcher { fill() }); fill()
 }
 private fun widget(symbol:String,title:String,sub:String,color:Int)=LinearLayout(this).apply { orientation=1; gravity=Gravity.START; setPadding(15,13,10,10); background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(color,blend(color,Color.BLACK,.24f))).apply { cornerRadius=28f }; addView(TextView(this@MainActivity).apply { text=symbol; textSize=22f; setTextColor(Color.WHITE) }); addView(TextView(this@MainActivity).apply { text=title; textSize=19f; typeface=Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); setPadding(0,5,0,0) }); addView(TextView(this@MainActivity).apply { text=sub; textSize=11f; setTextColor(0xfff0f2ff.toInt()); setPadding(0,2,0,0) }) }
 private fun blend(a:Int,b:Int,t:Float):Int { val r=(Color.red(a)*(1-t)+Color.red(b)*t).toInt(); val g=(Color.green(a)*(1-t)+Color.green(b)*t).toInt(); val bl=(Color.blue(a)*(1-t)+Color.blue(b)*t).toInt(); return Color.rgb(r,g,bl) }
 private fun fill() { if(!::grid.isInitialized)return; grid.removeAllViews(); val pm=packageManager; val apps=pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),PackageManager.MATCH_ALL).filter{it.activityInfo.packageName!=packageName}.sortedBy{it.loadLabel(pm).toString().lowercase()}; val q=search.text.toString().lowercase(); val shown=if(all||q.isNotEmpty()) apps.filter{it.loadLabel(pm).toString().lowercase().contains(q)} else apps.take(16); shown.forEachIndexed{idx,a-> val item=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(3,8,3,9);isClickable=true}; val icon=FrameLayout(this).apply{background=GradientDrawable().apply{setColor(iconColor(idx));cornerRadius=20f};addView(ImageView(this@MainActivity).apply{setImageDrawable(a.loadIcon(pm));scaleType=ImageView.ScaleType.FIT_CENTER},FrameLayout.LayoutParams(48,48,Gravity.CENTER))}; item.addView(icon,LinearLayout.LayoutParams(58,58)); item.addView(TextView(this).apply{text=a.loadLabel(pm);textSize=10.5f;gravity=Gravity.CENTER;setTextColor(fg);maxLines=2;setPadding(0,5,0,0)});item.setOnClickListener{pm.getLaunchIntentForPackage(a.activityInfo.packageName)?.let{startActivity(it)}};item.setOnLongClickListener{startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+a.activityInfo.packageName)));true};grid.addView(item,GridLayout.LayoutParams().apply{width=0;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f)}) } }
 private fun iconColor(i:Int)=intArrayOf(0xff5d8fe8.toInt(),0xff9a78dc.toInt(),0xffe87991.toInt(),0xffe8a34d.toInt(),0xff4cae9a.toInt(),0xff607bba.toInt())[i%6]
 private fun circleButton(s:String,act:()->Unit)=TextView(this).apply{text=s;textSize=22f;gravity=Gravity.CENTER;setTextColor(fg);background=shape(panel,50f);setOnClickListener{act()};layoutParams=LinearLayout.LayoutParams(44,44).apply{leftMargin=8}}
 private fun dockBtn(s:String,t:String,act:()->Unit)=TextView(this).apply{text="$s\n$t";textSize=11f;gravity=Gravity.CENTER;setTextColor(fg);setPadding(8,3,8,3);setOnClickListener{act()}}
 private fun shape(c:Int,r:Float)=GradientDrawable().apply{setColor(c);cornerRadius=r}
 private fun focusSearch(){search.requestFocus();(getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT)}
 private fun controlCenter(){ val names=arrayOf("Wi‑Fi","Bluetooth","Не беспокоить","Автоповорот","Настройки","Обои","Главный экран"); AlertDialog.Builder(this).setTitle("Центр управления").setItems(names){_,i->when(i){0->startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS));1->startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));2->startActivity(Intent(android.provider.Settings.ACTION_SOUND_SETTINGS));3->startActivity(Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS));4->startActivity(Intent(this,SettingsActivity::class.java));5->startActivity(Intent(Intent.ACTION_SET_WALLPAPER));6->showDefaultHomePrompt()}}.setNegativeButton("Закрыть",null).show() }
 companion object{const val ACTION_SET_HOME="app.lunqio.os.SET_HOME";const val REQ_HOME=701;const val REQ_NOTIFICATIONS=702}
}
