export const STANDARD_DNS_TYPES = ['A', 'AAAA', 'CNAME', 'TXT', 'MX', 'NS', 'SRV', 'CAA'] as const

export const RECORD_SET_TYPES = ['A', 'AAAA', 'TXT', 'MX', 'SRV'] as const
export type RecordSetType = (typeof RECORD_SET_TYPES)[number]
export type LoadBalanceMode = 'default' | 'random' | 'hashed'

export const POWERDNS_EXTENDED_TYPES = [
  'LOC', 'HINFO', 'RP', 'SSHFP', 'TLSA', 'DS', 'OPENPGPKEY', 'CERT', 'NAPTR', 'AFSDB', 'DNAME', 'PTR', 'ALIAS', 'E-ALIAS'
] as const

export const DNS_VALUE_TEXTAREA_TYPES = ['TXT', 'LOC', 'OPENPGPKEY', 'CERT', 'NAPTR'] as const
export type DnsValueTextareaType = (typeof DNS_VALUE_TEXTAREA_TYPES)[number]

export type StandardDnsType = (typeof STANDARD_DNS_TYPES)[number]
export type PowerDnsExtendedType = (typeof POWERDNS_EXTENDED_TYPES)[number]
export type DnsRecordType = StandardDnsType | PowerDnsExtendedType

const NO_WILDCARD_TYPES = new Set(['NS', 'TXT', 'SRV', 'DS'])

export const IPV4_REGEX = /^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$/
export const IPV6_REGEX = /^(?:(?:[0-9A-Fa-f]{1,4}:){7}[0-9A-Fa-f]{1,4}|(?:[0-9A-Fa-f]{1,4}:){1,7}:|(?:[0-9A-Fa-f]{1,4}:){1,6}:[0-9A-Fa-f]{1,4}|(?:[0-9A-Fa-f]{1,4}:){1,5}(?::[0-9A-Fa-f]{1,4}){1,2}|(?:[0-9A-Fa-f]{1,4}:){1,4}(?::[0-9A-Fa-f]{1,4}){1,3}|(?:[0-9A-Fa-f]{1,4}:){1,3}(?::[0-9A-Fa-f]{1,4}){1,4}|(?:[0-9A-Fa-f]{1,4}:){1,2}(?::[0-9A-Fa-f]{1,4}){1,5}|[0-9A-Fa-f]{1,4}:(?:(?::[0-9A-Fa-f]{1,4}){1,6})|:(?:(?::[0-9A-Fa-f]{1,4}){1,7}|:))$/
export const DOMAIN_REGEX = /^(?=.{1,253}\.?$)(?!-)(?:[a-zA-Z0-9_](?:[a-zA-Z0-9_-]{0,61}[a-zA-Z0-9_])?\.)+[a-zA-Z]{2,}\.?$/
export const HOST_REGEX = /^(\*|@|(\*\.)?[\p{L}\p{N}_](?:[\p{L}\p{N}_.-]{0,98}[\p{L}\p{N}_])?)$/u
export const SRV_HOST_REGEX = /^(@|[\p{L}\p{N}_](?:[\p{L}\p{N}_.-]{0,98}[\p{L}\p{N}_])?)$/u

const LOC_REGEX = /^(?:0\s+)?\d+\s+\d+(?:\.\d+)?\s+\d+(?:\.\d+)?\s+[NSns]\s+\d+\s+\d+(?:\.\d+)?\s+\d+(?:\.\d+)?\s+[EWew]\s+[-\d.]+\s*[mM]\s+[\d.]+\s*[mM]\s+[\d.]+\s*[mM]\s+[\d.]+\s*[mM]$/
const HINFO_REGEX = /^"[^"]*"\s+"[^"]*"$/
const SSHFP_REGEX = /^([0-9]{1,3})\s+([0-9]{1,3})\s+([0-9A-Fa-f]+)$/
const TLSA_REGEX = /^([0-9]{1,3})\s+([0-9]{1,3})\s+([0-9]{1,3})\s+([0-9A-Fa-f]+)$/
const DS_REGEX = /^([0-9]{1,5})\s+([0-9]{1,3})\s+([0-9]{1,3})\s+([0-9A-Fa-f]+)$/
const OPENPGPKEY_REGEX = /^[A-Za-z0-9+/=]{16,}$/
const CERT_REGEX = /^([0-9]{1,5})\s+([0-9]{1,5})\s+([0-9]{1,3})\s+(.+)$/
const NAPTR_REGEX = /^([0-9]{1,5})\s+([0-9]{1,5})\s+(.+)$/
const AFSDB_REGEX = /^(1|2)\s+(.+)$/

export type DnsRecordTypeMessages = {
  typeDesc?: Partial<Record<DnsRecordType, string>>
  valuePlaceholder?: Partial<Record<DnsRecordType, string>>
  valueTip?: Partial<Record<DnsRecordType, string>>
  validate?: Partial<Record<string, string>>
}

export function isPowerDnsProvider(dnsProvider?: string | null): boolean {
  return (dnsProvider || '').toLowerCase() === 'powerdns'
}

export function supportsGeoLineType(type?: string | null): boolean {
  return !isLineRoutingDisabledType(type)
}

export function isLineRoutingDisabledType(type?: string | null): boolean {
  if (!type) {
    return false
  }
  const normalized = type.toUpperCase()
  return normalized === 'ALIAS' || normalized === 'E-ALIAS' || normalized === 'NS'
}

export function getDnsTypeOptions(isPowerDns: boolean, recordSetMode = false): DnsRecordType[] {
  if (recordSetMode) {
    return [...RECORD_SET_TYPES]
  }
  return isPowerDns
    ? [...STANDARD_DNS_TYPES, ...POWERDNS_EXTENDED_TYPES]
    : [...STANDARD_DNS_TYPES]
}

export function normalizeLoadBalanceMode(value?: string | null): LoadBalanceMode {
  const mode = (value || '').toLowerCase()
  if (mode === 'random' || mode === 'pickrandom') return 'random'
  if (mode === 'hashed' || mode === 'pickhashed') return 'hashed'
  return 'default'
}

export function supportsRecordSetHealthCheck(type?: string | null): boolean {
  return type === 'A' || type === 'AAAA'
}

export function parseMultiRecordValues(raw: string): string[] {
  const values: string[] = []
  for (const line of (raw || '').split(/\r?\n/)) {
    if (line.includes(',')) {
      for (const part of line.split(',')) {
        const trimmed = part.trim()
        if (trimmed) values.push(trimmed)
      }
    } else {
      const trimmed = line.trim()
      if (trimmed) values.push(trimmed)
    }
  }
  return values
}

export function formatRecordSetValueForEdit(value: string): string {
  if (!value) return ''
  return value.split(',').map(item => item.trim()).filter(Boolean).join('\n')
}

export function validateRecordSetValues(
  type: string,
  rawValue: string,
  messages?: DnsRecordTypeMessages
): string | null {
  const validate = messages?.validate || {}
  const values = parseMultiRecordValues(rawValue)
  if (values.length < 2) {
    return validate.recordSetMinValues || 'Record set requires at least 2 values'
  }
  if (values.length > 100) {
    return validate.recordSetMaxValues || 'Record set supports up to 100 values'
  }
  for (const item of values) {
    if (type === 'MX') {
      const parts = item.split(/\s+/, 2)
      if (parts.length < 2) {
        return validate.recordSetMxFormat || 'MX record set value must be: priority domain'
      }
      const priorityError = isValidUnsigned16(parts[0]) ? null : (validate.srvNums || 'Invalid priority')
      if (priorityError) return priorityError
      if (!isValidDomainName(stripTrailingDot(parts[1]))) {
        return (validate.domainInvalid || '{type} record value must be a valid domain').replace('{type}', type)
      }
      continue
    }
    if (type === 'SRV') {
      const parts = item.split(/\s+/)
      if (parts.length !== 4) {
        return validate.srvParts || 'SRV value format must be: priority weight port target'
      }
      if (parts.slice(0, 3).some(part => !isValidUnsigned16(part))) {
        return validate.srvNums || 'SRV priority, weight and port must be integers from 0 to 65535'
      }
      if (!isValidDomainName(stripTrailingDot(parts[3]))) {
        return validate.srvTarget || 'SRV target must be a valid domain'
      }
      continue
    }
    const error = validateDnsRecordValue(type, item, messages)
    if (error) return error
  }
  const joined = values.join(',')
  if (joined.length > 2000) {
    return validate.valueTooLong || 'Value length cannot exceed 2000 characters'
  }
  return null
}

export function isAliasType(type?: string | null): boolean {
  return (type || '').toUpperCase() === 'ALIAS'
}

export function isEAliasType(type?: string | null): boolean {
  return (type || '').toUpperCase() === 'E-ALIAS'
}

export function isAliasFamilyType(type?: string | null): boolean {
  return isAliasType(type) || isEAliasType(type)
}

export function isAliasTypeDescWarning(type?: string | null): boolean {
  return isAliasType(type)
}

export function isPowerDnsExtendedType(type?: string | null): boolean {
  if (!type) return false
  return POWERDNS_EXTENDED_TYPES.includes(type.toUpperCase() as PowerDnsExtendedType)
}

export function isDnsValueTextareaType(type?: string | null): boolean {
  if (!type) return false
  return DNS_VALUE_TEXTAREA_TYPES.includes(type.toUpperCase() as DnsValueTextareaType)
}

function stripTrailingDot(value: string): string {
  return value.endsWith('.') ? value.slice(0, -1) : value
}

function isValidDomainName(value: string): boolean {
  return DOMAIN_REGEX.test(value) && !IPV4_REGEX.test(value)
}

function isValidByte(value: string): boolean {
  const parsed = Number(value)
  return Number.isInteger(parsed) && parsed >= 0 && parsed <= 255
}

function isValidUnsigned16(value: string): boolean {
  const parsed = Number(value)
  return Number.isInteger(parsed) && parsed >= 0 && parsed <= 65535
}

function getDsDigestHexLength(digestType: number): number | null {
  switch (digestType) {
    case 1: return 40
    case 2: return 64
    case 4: return 96
    default: return null
  }
}

function splitNaptrFields(rest: string): string[] {
  const fields: string[] = []
  let current = ''
  let inQuotes = false
  for (const char of rest) {
    if (char === '"') {
      inQuotes = !inQuotes
      current += char
      continue
    }
    if (!inQuotes && /\s/.test(char)) {
      if (current) {
        fields.push(current)
        current = ''
      }
      continue
    }
    current += char
  }
  if (current) fields.push(current)
  return fields
}

export function getTypeDescription(type: DnsRecordType, messages?: DnsRecordTypeMessages): string {
  return messages?.typeDesc?.[type] || ''
}

export function getValuePlaceholder(type: DnsRecordType, messages?: DnsRecordTypeMessages): string {
  return messages?.valuePlaceholder?.[type] || messages?.valuePlaceholder?.A || ''
}

export function getValueTip(type: DnsRecordType, messages?: DnsRecordTypeMessages): string {
  return messages?.valueTip?.[type] || ''
}

export function validateDnsHostRecord(
  type: string,
  value: string,
  messages?: DnsRecordTypeMessages
): string | null {
  const host = (value || '').trim()
  const validate = messages?.validate || {}

  if (!host) {
    if (type === 'NS') return validate.nsNameRequired || 'NS host record is required'
    return null
  }

  if (host.length > 100) {
    return validate.hostTooLong || 'Host record length cannot exceed 100 characters'
  }

  if (NO_WILDCARD_TYPES.has(type) && host.includes('*')) {
    return (validate.noWildcard || '{type} record does not support wildcard host record').replace('{type}', type)
  }

  const hostPattern = type === 'SRV' ? SRV_HOST_REGEX : HOST_REGEX
  if (!hostPattern.test(host)) {
    return validate.hostInvalid || 'Invalid host record format'
  }

  return null
}

export function validateDnsRecordValue(
  type: string,
  value: string,
  messages?: DnsRecordTypeMessages
): string | null {
  const recordValue = (value || '').trim()
  const validate = messages?.validate || {}

  if (!recordValue) {
    return validate.inputValue || 'Please enter record value'
  }

  if (recordValue.length > 500) {
    return validate.valueTooLong || 'Value length cannot exceed 500 characters'
  }

  switch (type) {
    case 'A':
      if (!IPV4_REGEX.test(recordValue)) return validate.aInvalid || 'A record value must be a valid IPv4 address'
      break
    case 'AAAA':
      if (!IPV6_REGEX.test(recordValue)) return validate.aaaaInvalid || 'AAAA record value must be a valid IPv6 address'
      break
    case 'CNAME':
    case 'NS':
    case 'MX':
    case 'DNAME':
    case 'PTR':
    case 'ALIAS':
    case 'E-ALIAS':
      if (!isValidDomainName(recordValue)) {
        return (validate.domainInvalid || '{type} record value must be a valid domain').replace('{type}', type)
      }
      break
    case 'TXT':
      if (recordValue.length >= 512) return validate.txtTooLong || 'TXT record value length must be less than 512 characters'
      if (!/^[a-zA-Z0-9 _\-~=:;/.@+^!*,]*$/.test(recordValue)) {
        return validate.txtInvalidChars || 'TXT record value contains invalid characters'
      }
      break
    case 'SRV': {
      const parts = recordValue.split(/\s+/)
      if (parts.length !== 4) return validate.srvParts || 'SRV value format must be: priority weight port target'
      if (parts.slice(0, 3).some(item => !isValidUnsigned16(item))) {
        return validate.srvNums || 'SRV priority, weight and port must be integers from 0 to 65535'
      }
      if (!isValidDomainName(parts[3])) return validate.srvTarget || 'SRV target must be a valid domain'
      break
    }
    case 'CAA': {
      const parts = recordValue.split(/\s+/, 3)
      if (parts.length !== 3) return validate.caaParts || 'CAA value format must be: flag tag value'
      if (!isValidByte(parts[0])) return validate.caaFlag || 'CAA flag must be an integer from 0 to 255'
      if (!/^[a-zA-Z][a-zA-Z0-9]*$/.test(parts[1])) return validate.caaTag || 'Invalid CAA tag format'
      if (!parts[2]?.trim()) return validate.caaValue || 'CAA value cannot be empty'
      break
    }
    case 'LOC':
      if (!LOC_REGEX.test(recordValue)) {
        return validate.locInvalid || 'Invalid LOC record format'
      }
      break
    case 'HINFO':
      if (!HINFO_REGEX.test(recordValue)) {
        return validate.hinfoInvalid || 'HINFO value must be two quoted strings'
      }
      break
    case 'RP': {
      const parts = recordValue.split(/\s+/, 2)
      if (parts.length !== 2) return validate.rpInvalid || 'RP value format must be: mbox-dname txt-dname'
      if (!isValidDomainName(stripTrailingDot(parts[0])) || !isValidDomainName(stripTrailingDot(parts[1]))) {
        return validate.rpDomainInvalid || 'Both RP domains must be valid'
      }
      break
    }
    case 'SSHFP': {
      const match = recordValue.match(SSHFP_REGEX)
      if (!match) return validate.sshfpInvalid || 'SSHFP value format must be: algorithm fp-type fingerprint'
      if (!isValidByte(match[1]) || !isValidByte(match[2])) {
        return validate.sshfpRangeInvalid || 'SSHFP algorithm and fingerprint type must be 0-255'
      }
      if (match[3].length < 40) return validate.sshfpFingerprintInvalid || 'SSHFP fingerprint must be hexadecimal'
      break
    }
    case 'TLSA': {
      const match = recordValue.match(TLSA_REGEX)
      if (!match) return validate.tlsaInvalid || 'TLSA value format must be: usage selector matching-type certificate-data'
      if (!isValidByte(match[1]) || !isValidByte(match[2]) || !isValidByte(match[3])) {
        return validate.tlsaRangeInvalid || 'TLSA usage, selector and matching type must be 0-255'
      }
      if (match[4].length < 8) return validate.tlsaCertInvalid || 'TLSA certificate-data must be hexadecimal'
      break
    }
    case 'DS': {
      const match = recordValue.match(DS_REGEX)
      if (!match) return validate.dsInvalid || 'DS value format must be: key-tag algorithm digest-type digest'
      if (!isValidUnsigned16(match[1])) {
        return validate.dsRangeInvalid || 'DS key-tag must be an integer from 0 to 65535'
      }
      if (!isValidByte(match[2]) || !isValidByte(match[3])) {
        return validate.dsRangeInvalid || 'DS algorithm and digest-type must be 0-255'
      }
      const digest = match[4]
      if (!/^[0-9A-Fa-f]+$/.test(digest)) {
        return validate.dsDigestInvalid || 'DS digest must be hexadecimal'
      }
      const expectedLength = getDsDigestHexLength(Number(match[3]))
      if (expectedLength !== null) {
        if (digest.length !== expectedLength) {
          return validate.dsDigestLengthInvalid || 'DS digest length does not match digest-type'
        }
      } else if (digest.length < 40) {
        return validate.dsDigestInvalid || 'DS digest must be hexadecimal'
      }
      break
    }
    case 'OPENPGPKEY':
      if (!OPENPGPKEY_REGEX.test(recordValue)) {
        return validate.openpgpkeyInvalid || 'OPENPGPKEY value must be valid Base64 encoded public key'
      }
      break
    case 'CERT': {
      const match = recordValue.match(CERT_REGEX)
      if (!match) return validate.certInvalid || 'CERT value format must be: type key-tag algorithm certificate-data'
      if (!isValidUnsigned16(match[1]) || !isValidUnsigned16(match[2]) || !isValidByte(match[3])) {
        return validate.certRangeInvalid || 'Invalid CERT numeric fields'
      }
      if (!match[4]?.trim()) return validate.certDataInvalid || 'CERT certificate-data cannot be empty'
      break
    }
    case 'NAPTR': {
      const match = recordValue.match(NAPTR_REGEX)
      if (!match) return validate.naptrInvalid || 'Invalid NAPTR record format'
      if (!isValidUnsigned16(match[1]) || !isValidUnsigned16(match[2])) {
        return validate.naptrRangeInvalid || 'NAPTR order and preference must be 0-65535'
      }
      if (splitNaptrFields(match[3]).length < 3) {
        return validate.naptrFieldsInvalid || 'NAPTR value must include flags, service, regexp and replacement'
      }
      break
    }
    case 'AFSDB': {
      const match = recordValue.match(AFSDB_REGEX)
      if (!match) return validate.afsdbInvalid || 'AFSDB value format must be: subtype hostname (subtype 1 or 2)'
      if (!isValidDomainName(stripTrailingDot(match[2].trim()))) {
        return validate.afsdbDomainInvalid || 'AFSDB hostname must be a valid domain'
      }
      break
    }
    default:
      break
  }

  return null
}
