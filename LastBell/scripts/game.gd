extends Node3D
const WALK_SPEED := 3.2
const RUN_SPEED := 5.0
const LOOK_SENS := 0.0025
var player: CharacterBody3D
var camera: Camera3D
var monster: CharacterBody3D
var stamina := 100.0
var sanity := 100.0
var has_key := false
var game_over := false
var message_time := 0.0
var message_label: Label
var hud: CanvasLayer
var flashlight: SpotLight3D
var rng := RandomNumberGenerator.new()
var objective := "Найди ключ от кабинета 213"
var held := {"left":false,"right":false,"forward":false,"back":false,"run":false}

func _ready() -> void:
	rng.randomize()
	_build_world()
	_build_player()
	_build_monster()
	_build_ui()
	_show_message("01:17 — Школа закрыта. Но кто-то оставил свет.",5.0)
	Input.mouse_mode = Input.MOUSE_MODE_CAPTURED

func _build_world() -> void:
	var world := WorldEnvironment.new()
	var env := Environment.new()
	env.background_mode = Environment.BG_SKY
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = Color(0.12,0.16,0.23)
	env.ambient_light_energy = 0.22
	env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	env.glow_enabled = true
	env.glow_intensity = 0.35
	env.fog_enabled = true
	env.fog_light_color = Color(0.19,0.22,0.28)
	env.fog_density = 0.025
	world.environment = env
	add_child(world)
	var floor_mat := _mat(Color(0.12,0.13,0.15),0.85)
	var wall_mat := _mat(Color(0.19,0.20,0.22),0.9)
	var tile_mat := _mat(Color(0.055,0.065,0.075),0.3)
	_box("Corridor floor",Vector3(0,-0.15,-18),Vector3(8,0.3,46),floor_mat)
	_box("Ceiling",Vector3(0,3.8,-18),Vector3(8,0.3,46),wall_mat)
	_box("Left wall",Vector3(-4,1.8,-18),Vector3(0.25,3.6,46),wall_mat)
	_box("Right wall",Vector3(4,1.8,-18),Vector3(0.25,3.6,46),wall_mat)
	for z in range(-39,5,6):
		_box("Floor tile",Vector3(0,0.012,float(z)),Vector3(7.7,0.025,0.04),tile_mat)
		_box("Ceiling beam",Vector3(0,3.55,float(z)),Vector3(8,0.18,0.22),wall_mat)
		_flicker_light(Vector3(0,3.25,float(z)-2.5),z)
	for z in [-9.0,-21.0,-33.0]:
		_box("Classroom divider",Vector3(-2.2,1.5,z),Vector3(3.5,3.0,0.18),wall_mat)
		_box("Door frame",Vector3(1.0,1.4,z),Vector3(1.8,2.8,0.18),_mat(Color(0.09,0.055,0.04)))
	_box("Room 213 door",Vector3(0,1.45,-40.5),Vector3(2.2,2.9,0.22),_mat(Color(0.10,0.055,0.045)))
	_box("Door plaque",Vector3(0,2.65,-40.36),Vector3(0.8,0.25,0.035),_mat(Color(0.52,0.39,0.17),0.4))
	for i in range(10):
		_box("Locker",Vector3(-3.45,1.2,-5.0-float(i)*3.2),Vector3(0.75,2.4,1.05),_mat(Color(0.12,0.16,0.18),0.55))
	for i in range(5):
		var z := -12.0-float(i)*5.0
		_box("Desk",Vector3(2.5,0.8,z),Vector3(1.5,0.12,1.0),_mat(Color(0.19,0.11,0.07)))
		_box("Desk leg",Vector3(2.5,0.4,z),Vector3(0.12,0.8,0.12),wall_mat)
	var key := _box("Brass key",Vector3(-1.7,1.08,-14),Vector3(0.28,0.06,0.12),_mat(Color(0.8,0.58,0.16),0.2))
	key.set_meta("interact","key")
	var note := _box("Crumpled note",Vector3(2.4,0.89,-23),Vector3(0.42,0.025,0.3),_mat(Color(0.72,0.68,0.54),0.9))
	note.set_meta("interact","note")
	var door := _box("Final door interaction",Vector3(0,1.3,-39.9),Vector3(1.8,2.6,0.12),_mat(Color(0.1,0.055,0.04)))
	door.set_meta("interact","door")
	var moon := OmniLight3D.new()
	moon.position=Vector3(0,3.0,-37)
	moon.light_color=Color(0.23,0.36,0.58)
	moon.light_energy=1.1
	moon.omni_range=9
	add_child(moon)

func _build_player() -> void:
	player=CharacterBody3D.new()
	player.position=Vector3(0,0.2,1.5)
	add_child(player)
	var collision:=CollisionShape3D.new()
	var shape:=CapsuleShape3D.new()
	shape.radius=0.34
	shape.height=1.7
	collision.shape=shape
	collision.position.y=0.85
	player.add_child(collision)
	camera=Camera3D.new()
	camera.position.y=1.55
	camera.fov=78
	player.add_child(camera)
	flashlight=SpotLight3D.new()
	flashlight.position=Vector3(0,-0.08,-0.12)
	flashlight.light_color=Color(0.78,0.86,1.0)
	flashlight.light_energy=4.2
	flashlight.spot_range=18
	flashlight.spot_angle=33
	flashlight.shadow_enabled=true
	camera.add_child(flashlight)

func _build_monster() -> void:
	monster=CharacterBody3D.new()
	monster.position=Vector3(0,0,-34)
	add_child(monster)
	var body:=MeshInstance3D.new()
	var mesh:=CapsuleMesh.new()
	mesh.radius=0.48
	mesh.height=2.7
	body.mesh=mesh
	body.position.y=1.35
	body.material_override=_mat(Color(0.008,0.009,0.012),0.95)
	monster.add_child(body)
	var head:=MeshInstance3D.new()
	var sphere:=SphereMesh.new()
	sphere.radius=0.3
	head.mesh=sphere
	head.position=Vector3(0,2.65,0)
	head.material_override=_mat(Color(0.01,0.01,0.012))
	monster.add_child(head)
	for x in [-0.12,0.12]:
		var eye:=MeshInstance3D.new()
		var e:=SphereMesh.new()
		e.radius=0.045
		eye.mesh=e
		eye.position=Vector3(x,2.67,-0.25)
		eye.material_override=_mat(Color(0.85,0.015,0.01),0.1,2.5)
		monster.add_child(eye)

func _build_ui() -> void:
	hud=CanvasLayer.new()
	add_child(hud)
	var panel:=ColorRect.new()
	panel.color=Color(0.015,0.02,0.03,0.68)
	panel.position=Vector2(22,22)
	panel.size=Vector2(650,150)
	hud.add_child(panel)
	var stats:=Label.new()
	stats.name="Stats"
	stats.position=Vector2(42,34)
	stats.add_theme_font_size_override("font_size",22)
	stats.text="ПОСЛЕДНИЙ ЗВОНОК\nРАССУДОК 100%   ВЫНОСЛИВОСТЬ 100%"
	hud.add_child(stats)
	var obj:=Label.new()
	obj.name="Objective"
	obj.position=Vector2(42,180)
	obj.add_theme_font_size_override("font_size",24)
	obj.text="ЗАДАЧА: "+objective
	hud.add_child(obj)
	message_label=Label.new()
	message_label.position=Vector2(0,300)
	message_label.size=Vector2(1440,120)
	message_label.horizontal_alignment=HORIZONTAL_ALIGNMENT_CENTER
	message_label.add_theme_font_size_override("font_size",32)
	hud.add_child(message_label)
	var cross:=Label.new()
	cross.text="+"
	cross.position=Vector2(704,1500)
	cross.add_theme_font_size_override("font_size",32)
	hud.add_child(cross)
	_make_button("◀",Vector2(40,2600),Vector2(110,110),"left")
	_make_button("▶",Vector2(270,2600),Vector2(110,110),"right")
	_make_button("▲",Vector2(155,2480),Vector2(110,110),"forward")
	_make_button("▼",Vector2(155,2720),Vector2(110,110),"back")
	_make_button("БЕЖАТЬ",Vector2(1120,2640),Vector2(250,110),"run")
	_make_button("ДЕЙСТВИЕ",Vector2(1090,2470),Vector2(280,120),"interact")
	_make_button("СВЕТ",Vector2(40,2420),Vector2(170,90),"light")

func _make_button(caption:String,pos:Vector2,size:Vector2,action:String)->void:
	var b:=Button.new()
	b.text=caption
	b.position=pos
	b.size=size
	b.add_theme_font_size_override("font_size",24)
	b.modulate=Color(0.75,0.8,0.9,0.78)
	b.button_down.connect(func():_button_action(action,true))
	b.button_up.connect(func():_button_action(action,false))
	hud.add_child(b)

func _button_action(action:String,down:bool)->void:
	if action in held:
		held[action]=down
	elif down and action=="interact":
		_interact()
	elif down and action=="light":
		flashlight.visible=not flashlight.visible

func _unhandled_input(event:InputEvent)->void:
	if event is InputEventMouseMotion and Input.mouse_mode==Input.MOUSE_MODE_CAPTURED:
		player.rotate_y(-event.relative.x*LOOK_SENS)
		camera.rotate_x(-event.relative.y*LOOK_SENS)
		camera.rotation.x=clamp(camera.rotation.x,-1.25,1.25)
	elif event is InputEventScreenDrag:
		# Android pointer drag works for finger and compatible S Pen input.
		if event.position.x>get_viewport().size.x*0.35:
			player.rotate_y(-event.relative.x*0.004)
			camera.rotate_x(-event.relative.y*0.004)
			camera.rotation.x=clamp(camera.rotation.x,-1.25,1.25)
	elif event is InputEventKey and event.pressed:
		if event.keycode==KEY_E or event.keycode==KEY_ENTER:
			_interact()
		elif event.keycode==KEY_ESCAPE:
			Input.mouse_mode=Input.MOUSE_MODE_VISIBLE

func _physics_process(delta:float)->void:
	if game_over:return
	message_time=maxf(0.0,message_time-delta)
	if message_time<=0:message_label.text=""
	var axis:=Vector2.ZERO
	axis.x=float(held["right"])-float(held["left"])
	axis.y=float(held["back"])-float(held["forward"])
	if Input.is_key_pressed(KEY_A):axis.x-=1
	if Input.is_key_pressed(KEY_D):axis.x+=1
	if Input.is_key_pressed(KEY_W):axis.y-=1
	if Input.is_key_pressed(KEY_S):axis.y+=1
	axis=axis.normalized()
	var running: bool = bool(held["run"]) or Input.is_key_pressed(KEY_SHIFT)
	var speed:=RUN_SPEED if running and stamina>1 else WALK_SPEED
	if running and axis.length()>0.1:stamina=maxf(0,stamina-delta*20)
	else:stamina=minf(100,stamina+delta*12)
	var direction:Vector3=(player.transform.basis*Vector3(axis.x,0,axis.y)).normalized()
	player.velocity.x=direction.x*speed
	player.velocity.z=direction.z*speed
	player.velocity.y-=20.0*delta
	player.move_and_slide()
	var distance:=monster.global_position.distance_to(player.global_position)
	if player.global_position.z < -17:
		var to_player:=player.global_position-monster.global_position
		to_player.y=0
		if to_player.length()>0.1:
			monster.look_at(Vector3(player.global_position.x,monster.global_position.y,player.global_position.z),Vector3.UP)
			monster.velocity=to_player.normalized()*(1.65 if distance>3 else 2.8)
			monster.move_and_slide()
	if distance<1.35:_end_game()
	if player.global_position.z < -20:sanity=maxf(20,sanity-delta*0.35)
	var stats:=hud.get_node_or_null("Stats") as Label
	if stats:stats.text="ПОСЛЕДНИЙ ЗВОНОК\nРАССУДОК %d%%   ВЫНОСЛИВОСТЬ %d%%"%[int(sanity),int(stamina)]

func _interact()->void:
	var from:=camera.global_position
	var to:=from-camera.global_transform.basis.z*3.2
	var query:=PhysicsRayQueryParameters3D.create(from,to)
	var hit:=get_world_3d().direct_space_state.intersect_ray(query)
	if hit.is_empty():
		_show_message("Здесь ничего нет.",1.5)
		return
	var collider:Variant=hit.collider
	if not collider is Node3D or not collider.has_meta("interact"):
		_show_message("Это не поможет.",1.5)
		return
	var what:String=collider.get_meta("interact")
	if what=="key":
		has_key=true
		collider.queue_free()
		objective="Доберись до кабинета 213"
		_update_objective()
		_show_message("Ты поднял старый латунный ключ. За спиной раздался звонок.",4)
	elif what=="note":
		_show_message("«НЕ ОБОРАЧИВАЙСЯ, КОГДА ОН НАЗОВЁТ ТВОЁ ИМЯ»",5)
	elif what=="door":
		if has_key:
			_show_message("Замок щёлкнул. За дверью кто-то шепчет… ГЛАВА 1 ЗАВЕРШЕНА.",8)
			objective="Глава 1 завершена"
			_update_objective()
		else:_show_message("Дверь заперта. Нужен ключ.",2)

func _end_game()->void:
	game_over=true
	message_label.text="ОН НАШЁЛ ТЕБЯ\nКОСНИСЬ ЭКРАНА, ЧТОБЫ НАЧАТЬ ЗАНОВО"
	message_label.position.y=1150
	message_label.add_theme_color_override("font_color",Color(0.9,0.02,0.02))
	var restart:=Button.new()
	restart.text="ПОВТОРИТЬ"
	restart.position=Vector2(560,1500)
	restart.size=Vector2(320,110)
	restart.pressed.connect(func():get_tree().reload_current_scene())
	hud.add_child(restart)

func _update_objective()->void:
	var label:=hud.get_node_or_null("Objective") as Label
	if label:label.text="ЗАДАЧА: "+objective

func _show_message(value:String,duration:float)->void:
	message_label.text=value
	message_time=duration

func _flicker_light(pos:Vector3,seed_value:int)->void:
	var light:=OmniLight3D.new()
	light.position=pos
	light.light_color=Color(0.62,0.72,0.9)
	light.light_energy=0.75
	light.omni_range=5.5
	add_child(light)
	if seed_value%3==0:
		var timer:=Timer.new()
		timer.wait_time=0.15
		timer.autostart=true
		timer.timeout.connect(func():light.light_energy=rng.randf_range(0.08,0.9))
		add_child(timer)

func _box(label:String,pos:Vector3,size:Vector3,material:Material)->StaticBody3D:
	var body:=StaticBody3D.new()
	body.name=label
	body.position=pos
	var mesh_instance:=MeshInstance3D.new()
	var mesh:=BoxMesh.new()
	mesh.size=size
	mesh_instance.mesh=mesh
	mesh_instance.material_override=material
	body.add_child(mesh_instance)
	var collision:=CollisionShape3D.new()
	var shape:=BoxShape3D.new()
	shape.size=size
	collision.shape=shape
	body.add_child(collision)
	add_child(body)
	return body

func _mat(color:Color,roughness:float=0.8,emission:float=0.0)->StandardMaterial3D:
	var m:=StandardMaterial3D.new()
	m.albedo_color=color
	m.roughness=roughness
	if emission>0:
		m.emission_enabled=true
		m.emission=color
		m.emission_energy_multiplier=emission
	return m
