package org.watchtower.alert;

import android.content.Context;
import android.graphics.Bitmap;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.tasks.components.containers.Embedding;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.text.textembedder.TextEmbedder;
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifier;
import org.json.*;
import java.util.*;

/** Single-shot CPU inference. No download, URL resolver or diagnostic upload. */
final class StrixModels {
    static JSONArray match(Context c, String query, JSONArray guides) throws Exception {
        if(query.isEmpty()||query.length()>2000||guides.length()>120)throw new IllegalArgumentException();
        TextEmbedder model=TextEmbedder.createFromOptions(c,TextEmbedder.TextEmbedderOptions.builder()
                .setBaseOptions(BaseOptions.builder().setModelAssetPath("language.tflite").build()).build());
        try {
            Embedding q=model.embed(query).embeddingResult().embeddings().get(0);
            List<double[]> scores=new ArrayList<>();
            for(int i=0;i<guides.length();i++){
                if(Thread.interrupted())throw new InterruptedException();
                String doc=guides.getString(i);
                if(doc.length()>700)throw new IllegalArgumentException();
                double v=TextEmbedder.cosineSimilarity(q,model.embed(doc).embeddingResult().embeddings().get(0));
                if(Double.isFinite(v))scores.add(new double[]{i,v});
            }
            scores.sort((a,b)->Double.compare(b[1],a[1]));
            JSONArray out=new JSONArray();
            for(int i=0;i<Math.min(scores.size(),4);i++)out.put(new JSONArray().put((int)scores.get(i)[0]).put(scores.get(i)[1]));
            return out;
        } finally {model.close();}
    }

    static JSONArray classify(Context c, Bitmap b) throws Exception {
        ImageClassifier model=ImageClassifier.createFromOptions(c,ImageClassifier.ImageClassifierOptions.builder()
               .setBaseOptions(BaseOptions.builder().setModelAssetPath("scene.tflite").build()).setMaxResults(5).build());
        var image=new BitmapImageBuilder(b).build();
        try {
            JSONArray out=new JSONArray();
            for(var item:model.classify(image).classificationResult().classifications().get(0).categories())
                out.put(new JSONObject().put("name",item.categoryName()).put("score",item.score()));
            return out;
        } finally {image.close();model.close();}
    }
}
