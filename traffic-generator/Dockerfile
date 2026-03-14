FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt generator.py ./
RUN pip install --no-cache-dir -r requirements.txt
CMD ["python", "generator.py"]

