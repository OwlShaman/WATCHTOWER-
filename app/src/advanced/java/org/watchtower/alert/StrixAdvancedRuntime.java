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
        "Do not provide treatment instructions, weapon guidance or combat tactics. " +
        "Use supplied offline reference material for relevant low-risk planning, acknowledge missing information, " +
        "and defer urgent or medical questions to the existing emergency guidance and professional help. " +
        "Do not execute actions or claim to dispatch help. Keep the answer concise.";

    private StrixAdvancedRuntime() {}

    public static String answer(Context context, String prompt, byte[] jpeg) throws Exception {
        if (!java.util.Arrays.asList(android.os.Build.SUPPORTED_64_BIT_ABIS).contains("arm64-v8a")) {
            throw new IllegalStateException("Advanced pilot requires ARM64");
        }
        if (prompt == null || prompt.trim().isEmpty() || prompt.length() > 8000 ||
                (jpeg != null && jpeg.length > 1000000)) {
            throw new IllegalArgumentException("Invalid or oversized request");
        }
        ActivityManager manager = context.getSystemService(ActivityManager.class);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(memory);
        // Conservative pilot threshold, not a certified device compatibility claim.
        if (memory.lowMemory || memory.availMem < 5L * 1024 * 1024 * 1024) {
            throw new IllegalStateException("Insufficient available memory for Advanced pilot");
        }
        Path root = context.getFilesDir().toPath().resolve("strix-advanced");
        StrixPackage.verifyAssets(root, Collections.singletonList(new StrixPackage.Asset(FILE, SIZE, SHA)));
        EngineConfig config = new EngineConfig(root.resolve(FILE).toString(),
                new Backend.CPU(), new Backend.CPU(), null, 4096, 1,
                context.getCacheDir().getAbsolutePath());
        try (Engine engine = new Engine(config)) {
            engine.initialize();
            ConversationConfig conversationConfig = new ConversationConfig(
                    Contents.Companion.of(SYSTEM));
            try (Conversation chat = engine.createConversation(conversationConfig)) {
                Contents contents = jpeg == null
                        ? Contents.Companion.of(prompt)
                        : Contents.Companion.of(new Content.ImageBytes(jpeg), new Content.Text(prompt));
                Message response = chat.sendMessage(contents, Collections.emptyMap(),
                        null, null, null, 512, new ThinkingConfig(false, 0));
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
    }
}
