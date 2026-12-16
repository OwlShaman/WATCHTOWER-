package org.watchtower.alert;

import android.app.ActivityManager;
import android.content.Context;
import com.google.ai.edge.litertlm.Backend;
import com.google.ai.edge.litertlm.Content;
import com.google.ai.edge.litertlm.Contents;
import com.google.ai.edge.litertlm.Conversation;
import com.google.ai.edge.litertlm.ConversationConfig;
import com.google.ai.edge.litertlm.Engine;
import com.google.ai.edge.litertlm.EngineConfig;
import com.google.ai.edge.litertlm.Message;
import com.google.ai.edge.litertlm.ThinkingConfig;
import java.nio.file.Path;
import java.util.Collections;

/** Opt-in debug-only Gemma E4B runtime. Invoke exclusively on a worker thread.
 * No cloud APIs, no executable tools, no automatic downloads.
 * Each call reconstructs bounded user context and releases native resources.
 */
public final class StrixAdvancedRuntime {
    public static final String FILE = "gemma-4-E4B-it.litertlm";
    static final long SIZE = 3654467584L;
    static final String SHA = "f335f2bfd1b758dc6476db16c0f41854bd6237e2658d604cbe566bcefd00a7bc";
    private static final String SYSTEM =
        "Experimental civilian preparedness assistant. Answer the user's actual question. " +
        "Distinguish visible evidence, user reports and assumptions. Never invent locations, measurements or hazards. " +
        "Do not certify a campsite, route, water source, medical diagnosis or emergency action as safe. " +
        "Do not invent medical treatment or provide weapon guidance or combat tactics. Relay relevant supplied first-aid checks faithfully. For a prolonged seizure, seek urgent medical help; seizure duration alone is never a CPR indication. Keep escalation and CPR criteria separate. Start CPR only for unresponsiveness with absent normal breathing or only gasping, never for labored breathing alone. Never guess tablet counts. " +
        "Use supplied offline reference material for relevant low-risk planning, acknowledge missing information, " +
        "and lead with urgent protective action and feasible help before secondary logistics. If communication is unavailable, provide immediate practical steps and conditional in-person alternatives. Do not contradict fixed local checks. " +
        "Do not execute actions or claim to dispatch help. Keep identities and quantities distinct. Calculate only when requested. Do not add numerical results to unrelated answers. Distinguish user reports from visible image evidence; unseen danger is not disproved by an image. Answer briefly and finish the response.";

    private StrixAdvancedRuntime() {}

    /** A bounded diagnostic for the UI. No private prompt, photo, or path is exposed. */
    public static final class PilotFailure extends Exception {
        PilotFailure(String message, Throwable cause){super(message,cause);}
    }

    public static String answer(Context context, String prompt, byte[] jpeg) throws Exception {
        final boolean visual=jpeg!=null;
        String stage="Validate request";
        long availableMiB=-1;
        long started=android.os.SystemClock.elapsedRealtime();
        try {
            if (!java.util.Arrays.asList(android.os.Build.SUPPORTED_64_BIT_ABIS).contains("arm64-v8a")) {
                throw new IllegalStateException("Advanced pilot requires ARM64");
            }
            if (prompt == null || prompt.trim().isEmpty() || prompt.length() > 8000 ||
                    (jpeg != null && jpeg.length > 1000000)) {
                throw new IllegalArgumentException("Invalid or oversized request");
            }
            stage="Check available RAM";
            ActivityManager manager = context.getSystemService(ActivityManager.class);
            ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
            manager.getMemoryInfo(memory);
            availableMiB=memory.availMem/(1024*1024);
            // Retain the low-memory safety gate. The provisional 4 GiB floor
            // allows the published ~3.3 GB CPU footprint plus some headroom;
            // it is not proof of compatibility on a particular phone.
            if (memory.lowMemory || availableMiB<4096) {
                throw new IllegalStateException("Low available RAM");
            }
            stage="Verify installed model";
            Path root = context.getFilesDir().toPath().resolve("strix-advanced");
            StrixPackage.verifyAssets(root, Collections.singletonList(new StrixPackage.Asset(FILE, SIZE, SHA)));
            stage="Configure native CPU runtime";
            // Match the upstream gallery pattern: enable vision only for an image request.
            // Smaller text context limits transient allocations in this pilot.
            EngineConfig config = new EngineConfig(root.resolve(FILE).toString(),
                    new Backend.CPU(), visual?new Backend.CPU():null, null, visual?4096:2048, visual?1:null,
                    context.getCacheDir().getAbsolutePath());
            stage="Initialize native runtime";
            try (Engine engine = new Engine(config)) {
                engine.initialize();
                stage="Create local conversation";
                ConversationConfig conversationConfig = new ConversationConfig(
                        Contents.Companion.of(SYSTEM));
                try (Conversation chat = engine.createConversation(conversationConfig)) {
                    stage=visual?"Generate photo response":"Generate text response";
                    Contents contents = jpeg == null
                            ? Contents.Companion.of(prompt)
                            : Contents.Companion.of(new Content.ImageBytes(jpeg), new Content.Text(prompt));
                    Message response = chat.sendMessage(contents, Collections.emptyMap(),
                            null, null, null, 512, new ThinkingConfig(false, 0));
                    stage="Validate generated response";
                    if (!response.getToolCalls().isEmpty()) {
                        throw new IllegalStateException("Unexpected tool call");
                    }
                    StringBuilder text = new StringBuilder();
                    for (Content c : response.getContents().getContents()) {
                        if (c instanceof Content.Text) text.append(((Content.Text)c).getText());
                    }
                    String answer = text.toString().trim();
                    if (answer.isEmpty() || answer.length() > 12000) {
                        throw new IllegalStateException("No bounded text response");
                    }
                    return answer;
                }
            }
        } catch(Exception|LinkageError|OutOfMemoryError failure){
            String kind=failure.getClass().getSimpleName();
            // Only categorize known native statuses; never return raw exception text
            // because it can contain a private filename or user-supplied content.
            String raw=failure.getMessage();
            if(raw!=null)for(String code:new String[]{"RESOURCE_EXHAUSTED","INVALID_ARGUMENT","UNIMPLEMENTED","FAILED_PRECONDITION","NOT_FOUND","INTERNAL","UNAVAILABLE"}){
                if(raw.contains(code)){kind+=" ("+code+")";break;}
            }
            String message=stage+" failed: "+kind+". Mode: "+(visual?"photo":"text")+
                ". CPU backend. Available RAM at start: "+(availableMiB<0?"unknown":availableMiB+" MiB")+
                ". Elapsed: "+(android.os.SystemClock.elapsedRealtime()-started)/1000+" s.";
            if("Check available RAM".equals(stage))message+=" Close other apps and try a text-only question.";
            if("Verify installed model".equals(stage))message+=" Do not remove the model yet; verify its installation first.";
            throw new PilotFailure(message,failure);
        }
    }
}
