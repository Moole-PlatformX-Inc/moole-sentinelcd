{{- define "moole-sentinelcd.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" -}}
{{- end }}

{{- define "moole-sentinelcd.fullname" -}}
{{- if .Values.fullnameOverride -}}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" -}}
{{- else -}}
{{- printf "%s-%s" .Release.Name .Chart.Name | trunc 63 | trimSuffix "-" -}}
{{- end -}}
{{- end }}

{{- define "moole-sentinelcd.labels" -}}
helm.sh/chart: {{ printf "%s-%s" .Chart.Name .Chart.Version | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service | quote }}
app.kubernetes.io/instance: {{ .Release.Name | quote }}
app.kubernetes.io/name: {{ include "moole-sentinelcd.name" . | quote }}
{{- end }}

{{- define "moole-sentinelcd.serviceName" -}}
{{- printf "%s-%s" (include "moole-sentinelcd.fullname" .root) .component | trunc 63 | trimSuffix "-" -}}
{{- end }}

{{- define "moole-sentinelcd.image" -}}
{{- $registry := .root.Values.image.registry -}}
{{- $tag := .root.Values.image.tag -}}
{{- $name := .imageName -}}
{{- printf "%s/%s:%s" $registry $name $tag -}}
{{- end }}
