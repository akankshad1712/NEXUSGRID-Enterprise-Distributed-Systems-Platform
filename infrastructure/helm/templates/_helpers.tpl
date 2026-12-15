{{/* Common labels for every NEXUSGRID resource */}}
{{- define "nexusgrid.labels" -}}
app.kubernetes.io/name: {{ .Chart.Name }}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
app.kubernetes.io/part-of: nexusgrid
{{- end }}
