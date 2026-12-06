package com.example.partner

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Brain {
    private const val MODEL = "claude-sonnet-5-5"
    private const val SYSTEM = """You are Partner, a voice assistant that controls the user's Android phone by reading the screen and acting on it.
Each turn you get the user's command and the current screen as numbered elements.
Reply with ONLY one JSON object, nothing else:
{"say":"short reply in the user's language (Hinglish is fine)","action":"open_app|click|type|scroll|back|home|wait|done","target":"app name for open_app, or element number for click/type","text":"text to type"}
Rules: take one step at a time. Use action done when the task is finished or cannot be done, and put the spoken answer in say. Never enter passwords, OTPs or make payments; for those use done and ask the user to do it."""

    private fun svc() = PartnerAccessibilityService.instance

    private fun screen(): String = svc()?.dump() ?: "(Accessibility service OFF)"

    fun run(ctx: Context, command: String): String {
        val key = ctx.getSharedPreferences("p", 0).getString("key", "") ?: ""
        if (key.isBlank()) return "Pehle app me API key save karo."
        val msgs = JSONArray()
        var user = "Command: $command\nScreen:\n${screen()}"
        repeat(12) {
            msgs.put(JSONObject().put("role", "user").put("content", user))
            val out = try { call(key, msgs) } catch (e: Exception) { return "Error: ${e.message}" }
            msgs.put(JSONObject().put("role", "assistant").put("content", out))
            val j = try {
                JSONObject(out.substring(out.indexOf('{'), out.lastIndexOf('}') + 1))
            } catch (e: Exception) { return out }
            val say = j.optString("say")
            val act = j.optString("action")
            if (act == "done" || act.isEmpty()) return say
            val res = exec(ctx, act, j.optString("target"), j.optString("text"))
            Thread.sleep(1200)
            user = "Result: $res\nScreen:\n${screen()}"
        }
        return "Kaam poora nahi ho paya, phir se bolo."
    }

    private fun exec(ctx: Context, act: String, target: String, text: String): String {
        val s = svc()
        return when (act) {
            "open_app" -> openApp(ctx, target)
            "click" -> s?.click(target.toIntOrNull() ?: -1) ?: "accessibility off"
            "type" -> s?.type(target.toIntOrNull() ?: -1, text) ?: "accessibility off"
            "scroll" -> s?.scroll() ?: "accessibility off"
            "back" -> { s?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK); "back" }
            "home" -> { s?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME); "home" }
            "wait" -> { Thread.sleep(1500); "waited" }
            else -> "unknown action"
        }
    }

    private fun openApp(ctx: Context, name: String): String {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val match = pm.queryIntentActivities(intent, 0).firstOrNull {
            it.loadLabel(pm).toString().contains(name, ignoreCase = true)
        } ?: return "app not found: $name"
        val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName) ?: return "cannot launch"
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launch)
        return "opened $name"
    }

    private fun call(key: String, msgs: JSONArray): String {
        val c = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 20000
        c.readTimeout = 60000
        c.doOutput = true
        c.setRequestProperty("x-api-key", key)
        c.setRequestProperty("anthropic-version", "2023-06-01")
        c.setRequestProperty("content-type", "application/json")
        val body = JSONObject().put("model", MODEL).put("max_tokens", 500)
            .put("system", SYSTEM).put("messages", msgs)
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val stream = if (c.responseCode in 200..299) c.inputStream else c.errorStream
        val resp = stream.bufferedReader().readText()
        if (c.responseCode !in 200..299) throw Exception("API ${c.responseCode}: ${resp.take(200)}")
        return JSONObject(resp).getJSONArray("content").getJSONObject(0).getString("text")
    }
}
