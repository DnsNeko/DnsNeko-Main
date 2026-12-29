import { ElMessageBox } from 'element-plus'

export interface DsNsCheckResult {
  hasNs: boolean
  nsCount: number
}

export interface DsRecordConfirmMessages {
  title: string
  noNs: string
  hasNs: string
  confirmAdd: string
  confirmEdit: string
  cancel: string
}

export async function confirmDsRecordSubmit(
  checkFn: () => Promise<DsNsCheckResult>,
  messages: DsRecordConfirmMessages,
  isEdit = false
): Promise<boolean> {
  const result = await checkFn()
  const message = result.hasNs ? messages.hasNs : messages.noNs
  try {
    await ElMessageBox.confirm(message, messages.title, {
      confirmButtonText: isEdit ? messages.confirmEdit : messages.confirmAdd,
      cancelButtonText: messages.cancel,
      type: 'warning'
    })
    return true
  } catch {
    return false
  }
}
