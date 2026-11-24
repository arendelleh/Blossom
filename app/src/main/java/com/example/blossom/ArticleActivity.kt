package com.example.blossom

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.RadioButton
import android.widget.RadioGroup

class ArticleActivity : BlossomActivity() {
    private var selectedAnswer=-1
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        selectedAnswer=state?.getInt("answer",-1) ?: -1
        screen("Body literacy")
        val status=text(getString(R.string.loading))
        val id=intent.getLongExtra("article_id",-1)
        io({ database.lessons().find { it.id==id } }) { result -> result.onSuccess { loaded ->
            if(loaded==null) { status.setText(R.string.lesson_missing); return@onSuccess }
            var lesson:Lesson=loaded
            status.visibility=android.view.View.GONE
            text(lesson.category.uppercase(),12,true)
            text(lesson.title,27,true)
            text(lesson.body,18)
            text("Educational information, not a diagnosis or treatment plan.",13)
            val bookmark=button(if(lesson.bookmarked) "Remove bookmark" else "Save lesson") { }
            bookmark.setOnClickListener {
                bookmark.isEnabled=false
                val value=!lesson.bookmarked
                io({ database.bookmark(id,value) }) { saved ->
                    bookmark.isEnabled=true
                    saved.onSuccess { lesson=lesson.copy(bookmarked=value); bookmark.text=if(value) "Remove bookmark" else "Save lesson" }
                        .onFailure { message(getString(R.string.storage_error)) }
                }
            }
            card {
                text("A moment to check your understanding",21,true)
                text(lesson.question,17,true)
                val group=RadioGroup(this)
                lesson.answers.forEachIndexed { index,answer -> group.addView(RadioButton(this).apply {
                    this.id=android.view.View.generateViewId(); text=answer; tag=index; minHeight=dp(52); textSize=16f; setTextColor(android.graphics.Color.rgb(66,39,53))
                }) }
                body.addView(group)
                if(selectedAnswer in lesson.answers.indices) (group.getChildAt(selectedAnswer) as RadioButton).isChecked=true
                group.setOnCheckedChangeListener { _,checkedId -> selectedAnswer=group.findViewById<RadioButton>(checkedId)?.tag as? Int ?: -1 }
                val feedback=text(if(lesson.completed) "✓ Lesson completed. You can revisit the question any time." else "Answer correctly to grow one learning petal.")
                feedback.accessibilityLiveRegion=android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
                val check=button("Check answer") { }
                check.setOnClickListener {
                    if(selectedAnswer !in lesson.answers.indices) { feedback.setText(R.string.choose_answer); return@setOnClickListener }
                    if(selectedAnswer!=lesson.correct) { feedback.text=getString(R.string.try_again,lesson.explanation); return@setOnClickListener }
                    check.isEnabled=false
                    io({ database.complete(id,selectedAnswer) }) { completed ->
                        check.isEnabled=true
                        completed.onSuccess { lesson=lesson.copy(completed=true); feedback.text=getString(R.string.correct_answer,lesson.explanation) }
                            .onFailure { feedback.setText(R.string.storage_error) }
                    }
                }
            }
            text("References",21,true)
            text(lesson.source,14)
            text("Content checked against linked references: ${LessonLibrary.reviewed}. Not reviewed by a clinician.",12)
            button("Open source in browser") { open(lesson.url) }
            if(id==6L) button("UNICEF · Menstrual health and hygiene") { open("https://www.unicef.org/documents/guidance-menstrual-health-and-hygiene") }
            navigation()
        }.onFailure { status.setText(R.string.load_error) } }
    }
    private fun open(url:String) {
        try { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url))) }
        catch(_:ActivityNotFoundException) { toast(R.string.source_unavailable) }
    }
    override fun onSaveInstanceState(out:Bundle) { out.putInt("answer",selectedAnswer); super.onSaveInstanceState(out) }
}
