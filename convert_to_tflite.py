import tensorflow as tf
from transformers import TFDistilBertForSequenceClassification
import os

print("Starting TFLite Conversion...")

model_path = "./gramai_fraud_model"

if not os.path.exists(model_path):
    print(f"Error: Could not find trained model at {model_path}. Please run train_gramai.py first.")
    exit(1)

# Load the trained model into TensorFlow
print("Loading model from PyTorch into TensorFlow...")
# We use from_pt=True because we trained it using PyTorch in train_gramai.py
try:
    model = TFDistilBertForSequenceClassification.from_pretrained(model_path, from_pt=True)
except Exception as e:
    print("Error loading model. Ensure you have the PyTorch model saved.", e)
    exit(1)

# Create a concrete function for TFLite conversion
print("Tracing the model...")
callable_model = tf.function(model.call)
concrete_func = callable_model.get_concrete_function(
    input_ids=tf.TensorSpec([None, 128], tf.int32, name="input_ids"),
    attention_mask=tf.TensorSpec([None, 128], tf.int32, name="attention_mask")
)

# Convert to TFLite
print("Converting to TFLite...")
converter = tf.lite.TFLiteConverter.from_concrete_functions([concrete_func])
converter.target_spec.supported_ops = [
    tf.lite.OpsSet.TFLITE_BUILTINS, # enable TensorFlow Lite ops.
    tf.lite.OpsSet.SELECT_TF_OPS # enable TensorFlow ops.
]
tflite_model = converter.convert()

# Save the TFLite model
output_tflite_path = "gramai_fraud_model.tflite"
with open(output_tflite_path, "wb") as f:
    f.write(tflite_model)

print(f"Conversion Complete! Saved to {output_tflite_path}.")
print("You can now place this file into your Android App's 'assets' folder.")
