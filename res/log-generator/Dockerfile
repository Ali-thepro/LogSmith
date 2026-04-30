FROM python:3.11-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY log_gen ./log_gen
COPY formats ./formats

# Python output is line-buffered so docker logs stream correctly.
ENV PYTHONUNBUFFERED=1

ENTRYPOINT ["python", "-m", "log_gen"]
CMD ["list-formats"]
