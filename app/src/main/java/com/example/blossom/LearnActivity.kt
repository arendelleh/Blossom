package com.example.blossom

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*

class LearnActivity : BlossomActivity() {
    private var query=""
    private var category="All topics"
    private var savedOnly=false
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        query=state?.getString("query") ?: ""; category=state?.getString("category") ?: "All topics"; savedOnly=state?.getBoolean("saved") ?: false
    }
    override fun onResume() {
        super.onResume()
        screen("Learn & blossom")
        text("Short lessons. Trusted references. Learn at your own pace.",16)
        val searchLabel=text("Find a lesson",16,true)
        val search=EditText(this).apply { hint="Search lessons"; setSingleLine(true); setText(query); id=R.id.lesson_search; setTextColor(android.graphics.Color.rgb(66,39,53)) }
        searchLabel.labelFor=search.id; body.addView(search)
        val topics=listOf("All topics")+LessonLibrary.lessons.map { it.category }.distinct()
        val filter=Spinner(this).apply { contentDescription="Lesson topic"; minimumHeight=dp(48); adapter=ArrayAdapter(this@LearnActivity,android.R.layout.simple_spinner_dropdown_item,topics); setSelection(topics.indexOf(category).coerceAtLeast(0)) }
        body.addView(filter)
        val saved=CheckBox(this).apply { setText(R.string.saved_lessons_only); isChecked=savedOnly; minHeight=dp(48) }; body.addView(saved)
        val summary=text(getString(R.string.loading))
        val list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }; body.addView(list)
        navigation()
        var lessons:List<Lesson>?=null
        fun render() {
            val all=lessons ?: return
            val visible=all.filter { (category=="All topics" || it.category==category) && (!savedOnly || it.bookmarked) && (it.title.contains(query,true) || it.body.contains(query,true)) }
            summary.text=getString(R.string.learning_summary,all.count { it.completed },all.size,visible.size)
            list.removeAllViews(); val parent=body; body=list
            if(visible.isEmpty()) text("No matching lessons. Try another topic, clear the search, or turn off Saved lessons only.")
            visible.forEach { lesson -> card {
                text(lesson.category.uppercase(),12,true)
                text(lesson.title,21,true)
                text("${if(lesson.completed) "✓ Completed" else "Ready to explore"}${if(lesson.bookmarked) " · Saved" else ""}",14)
                button("Open lesson") { startActivity(Intent(this,ArticleActivity::class.java).putExtra("article_id",lesson.id)) }
            } }
            body=parent
        }
        search.addTextChangedListener(object:TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) { query=s.toString(); render() }
            override fun afterTextChanged(s:Editable?) {}
        })
        filter.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent:AdapterView<*>?) {}
            override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long) { category=topics[position]; render() }
        }
        saved.setOnCheckedChangeListener { _,checked -> savedOnly=checked; render() }
        io({ database.lessons() }) { result -> result.onSuccess { lessons=it; render() }.onFailure { summary.setText(R.string.load_error) } }
    }
    override fun onSaveInstanceState(out:Bundle) { out.putString("query",query); out.putString("category",category); out.putBoolean("saved",savedOnly); super.onSaveInstanceState(out) }
}
