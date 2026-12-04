package com.example.bugtracker
import android.os.Bundle
import android.widget.*
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.*
import kotlinx.coroutines.launch
import java.util.UUID
class DraftModel(private val state:SavedStateHandle):ViewModel(){
 fun get(k:String)=state.get<String>(k) ?: ""
 fun set(k:String,v:String){state[k]=v}
 fun clear(){listOf("id","title","description","priority","status","created").forEach{set(it,"")}}
}
class MainActivity:ComponentActivity(){
 private val draft:DraftModel by viewModels(); private lateinit var repo:Repository
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState); repo=Repository(applicationContext); Repository.periodic(this); Repository.schedule(this)
 val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,24,24,24)}; val scroll=ScrollView(this);scroll.addView(root);setContentView(scroll)
 root.addView(TextView(this).apply{text="Bug Tracker";textSize=26f})
 fun field(key:String,hintText:String,default:String=""):EditText=EditText(this).apply{hint=hintText;setText(draft.get(key).ifEmpty{default});addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,a:Int,c:Int,f:Int){};override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){draft.set(key,s.toString())};override fun afterTextChanged(s:android.text.Editable?){} });root.addView(this)}
 val title=field("title","Title");val desc=field("description","Description");val priority=field("priority","Priority: Low / Medium / High","Medium");val status=field("status","Status: Open / In progress / Resolved","Open")
 fun reset(){draft.clear();title.setText("");desc.setText("");priority.setText("Medium");status.setText("Open")}
 fun button(label:String,action:()->Unit){root.addView(Button(this).apply{text=label;setOnClickListener{action()}})}
 button("Save issue"){val t=title.text.toString().trim();val p=priority.text.toString();val s=status.text.toString();if(t.isEmpty() || p !in listOf("Low","Medium","High") || s !in listOf("Open","In progress","Resolved")){Toast.makeText(this,"Check title, priority and status",Toast.LENGTH_SHORT).show()}else{val i=Issue(draft.get("id").ifEmpty{UUID.randomUUID().toString()},t,desc.text.toString(),p,s,draft.get("created").toLongOrNull() ?: System.currentTimeMillis());lifecycleScope.launch{repo.save(i);reset()}}}
 button("Clear draft"){reset()};button("Sync now"){Repository.schedule(this)}
 val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(list)
 lifecycleScope.launch{repeatOnLifecycle(Lifecycle.State.STARTED){repo.issues.collect{items->list.removeAllViews();for(i in items){list.addView(TextView(this@MainActivity).apply{text="${i.title} • ${i.priority} • ${i.status}\n${i.description}\n${if(i.pending) "Pending sync" else "Synced"}";textSize=16f});list.addView(Button(this@MainActivity).apply{text="Edit";setOnClickListener{draft.set("id",i.id);draft.set("created",i.createdAt.toString());title.setText(i.title);desc.setText(i.description);priority.setText(i.priority);status.setText(i.status)}});list.addView(Button(this@MainActivity).apply{text="Delete";setOnClickListener{lifecycleScope.launch{repo.delete(i);if(draft.get("id")==i.id)reset()}}})}}}}
 }
}
