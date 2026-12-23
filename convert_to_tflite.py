import os

import tensorflow as tf
from transformers import TFDistilBertForSequenceClassification

MODEL_PATH = "./gramai_fraud_model"
OUTPUT_TFLITE_PATH = "gramai_fraud_model.tflite"
MAX_LENGTH = 128
QUANTIZE_DYNAMIC = True

print("Starting TFLite Conversion...")

if not os.path.exists(MODEL_PATH):
    raise SystemExit(
        f"Error: Could not find trained model at {MODEL_PATH}. Please run train_gramai.py first."
    )

# Load the trained PyTorch checkpoint into TensorFlow
print("Loading model from PyTorch into TensorFlow...")
try:
    model = TFDistilBertForSequenceClassification.from_pretrained(MODEL_PATH, from_pt=True)
except Exception as e:
    raise SystemExit(f"Error loading model from {MODEL_PATH}: {e}")

# Trace with fixed [1, 128] shape matching ScamDetector.kt on Android
print(f"Tracing the model with max_length={MAX_LENGTH}...")
callable_model = tf.function(
    lambda input_ids, attention_mask: model(
        input_ids=input_ids,
        attention_mask=attention_mask,
        training=False,
    ).logits
)
concrete_func = callable_model.get_concrete_function(
    input_ids=tf.TensorSpec([1, MAX_LENGTH], tf.int32, name="input_ids"),
    attention_mask=tf.TensorSpec([1, MAX_LENGTH], tf.int32, name="attention_mask"),
)

# Convert to TFLite
print("Converting to TFLite...")
converter = tf.lite.TFLiteConverter.from_concrete_functions([concrete_func])
converter.target_spec.supported_ops = [
    tf.lite.OpsSet.TFLITE_BUILTINS,
    tf.lite.OpsSet.SELECT_TF_OPS,
]
if QUANTIZE_DYNAMIC:
    print("Applying dynamic-range quantization to reduce APK asset size...")
    converter.optimizations = [tf.lite.Optimize.DEFAULT]

tflite_model = converter.convert()

with open(OUTPUT_TFLITE_PATH, "wb") as f:
    f.write(tflite_model)

size_mb = os.path.getsize(OUTPUT_TFLITE_PATH) / (1024 * 1024)
print(f"Conversion Complete! Saved to {OUTPUT_TFLITE_PATH} ({size_mb:.1f} MB).")
print(
    "Copy gramai_fraud_model.tflite (and gramai_fraud_model/vocab.txt if updated) "
    "into app/src/main/assets/."
)
